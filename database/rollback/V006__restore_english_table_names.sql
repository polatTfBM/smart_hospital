-- V006 geçişini geri alır: tablo adlarını İngilizceye döndürür, fonksiyon ve prosedürlerin eski hâlini kurar.
-- Satır silmez. Yalnızca V006 uygulanmış veritabanında çalıştırılır; Java kodu da eski sürüme döndürülmelidir.
-- Çalıştırma: psql -d smart_hospital -X -v ON_ERROR_STOP=1 -f database/rollback/V006__restore_english_table_names.sql
BEGIN;

ALTER TABLE public.roller                         RENAME TO roles;
ALTER TABLE public.kullanicilar                   RENAME TO users;
ALTER TABLE public.kullanici_rolleri              RENAME TO user_roles;
ALTER TABLE public.bolumler                       RENAME TO departments;
ALTER TABLE public.doktorlar                      RENAME TO doctors;
ALTER TABLE public.doktor_calisma_saatleri        RENAME TO doctor_schedules;
ALTER TABLE public.hastalar                       RENAME TO patients;
ALTER TABLE public.randevu_oncelikleri            RENAME TO appointment_priorities;
ALTER TABLE public.randevu_durumlari              RENAME TO appointment_statuses;
ALTER TABLE public.randevular                     RENAME TO appointments;
ALTER TABLE public.muayene_kayitlari              RENAME TO medical_records;
ALTER TABLE public.tanilar                        RENAME TO diagnoses;
ALTER TABLE public.muayene_tanilari               RENAME TO medical_record_diagnoses;
ALTER TABLE public.tetkikler                      RENAME TO examinations;
ALTER TABLE public.tetkik_sonuclari               RENAME TO examination_results;
ALTER TABLE public.ilaclar                        RENAME TO medications;
ALTER TABLE public.receteler                      RENAME TO prescriptions;
ALTER TABLE public.recete_kalemleri               RENAME TO prescription_items;
ALTER TABLE public.ilac_kullanim_kayitlari        RENAME TO medication_administration_logs;
ALTER TABLE public.sikayet_basvurulari            RENAME TO triage_requests;
ALTER TABLE public.hasta_etkinlestirme_kodlari    RENAME TO patient_activation_codes;

-- Smart Hospital: trigger ve prosedürlerin ortak yardımcı fonksiyonları
-- Çalıştırma sırası: migrations/V001 -> functions.sql -> triggers.sql -> procedures.sql

-- Randevu süresi (dakika). Tabloda süre sütunu olmadığı için tek yerden yönetilir.
CREATE OR REPLACE FUNCTION public.fn_appointment_slot_minutes()
RETURNS integer
LANGUAGE sql IMMUTABLE
AS $$ SELECT 30 $$;

-- Hastanenin yerel saati. Bağlantının saat dilimi ayarından etkilenmez.
CREATE OR REPLACE FUNCTION public.fn_hospital_now()
RETURNS timestamp
LANGUAGE sql STABLE
AS $$ SELECT now() AT TIME ZONE 'Europe/Istanbul' $$;

-- Durum adından kimliği bulur; ad tanımlı değilse anlaşılır hata verir.
CREATE OR REPLACE FUNCTION public.fn_appointment_status_id(p_status_name text)
RETURNS bigint
LANGUAGE plpgsql STABLE
SET search_path = public, pg_temp
AS $$
DECLARE
    v_status_id bigint;
BEGIN
    SELECT status_id INTO v_status_id
    FROM appointment_statuses
    WHERE status_name = p_status_name;

    IF v_status_id IS NULL THEN
        RAISE EXCEPTION 'Randevu durumu tanımlı değil: %', p_status_name;
    END IF;
    RETURN v_status_id;
END;
$$;

-- Smart Hospital: trigger'lar (PostgreSQL 14 ve üzeri)
-- Önce functions.sql çalıştırılmalıdır. Tabloları ve var olan verileri değiştirmez.

-- ------------------------------------------------------------
-- 1. trg_check_doctor_schedule
-- Randevunun, doktorun müsait bir çalışma aralığına sığmasını zorunlu kılar.
-- schedule_id boşsa uygun çalışma aralığını bulup yazar.
-- ------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.fn_check_doctor_schedule()
RETURNS trigger
LANGUAGE plpgsql
SET search_path = public, pg_temp
AS $$
DECLARE
    v_cancelled_id bigint := fn_appointment_status_id('İptal Edildi');
    v_start        timestamp := NEW.appointment_date + NEW.appointment_time;
    v_end          timestamp := v_start + make_interval(mins => fn_appointment_slot_minutes());
    v_schedule_id  bigint;
BEGIN
    IF NEW.status_id = v_cancelled_id THEN
        RETURN NEW;
    END IF;

    IF TG_OP = 'UPDATE' THEN
        IF (NEW.doctor_id, NEW.appointment_date, NEW.appointment_time)
           IS NOT DISTINCT FROM (OLD.doctor_id, OLD.appointment_date, OLD.appointment_time)
           AND OLD.status_id <> v_cancelled_id
           -- Çalışma kaydı silinince schedule_id boşalır; bu işlem engellenmez.
           AND (NEW.schedule_id IS NULL OR NEW.schedule_id IS NOT DISTINCT FROM OLD.schedule_id)
        THEN
            RETURN NEW;
        END IF;
        -- Randevu taşındıysa eski çalışma aralığı geçersizdir, yeniden aranır.
        IF NEW.schedule_id IS NOT DISTINCT FROM OLD.schedule_id THEN
            NEW.schedule_id := NULL;
        END IF;
    END IF;

    SELECT s.schedule_id INTO v_schedule_id
    FROM doctor_schedules s
    WHERE s.doctor_id = NEW.doctor_id
      AND s.work_date = NEW.appointment_date
      AND s.is_available
      AND v_start >= s.work_date + s.start_time
      AND v_end   <= s.work_date + s.end_time
      AND (NEW.schedule_id IS NULL OR s.schedule_id = NEW.schedule_id)
    ORDER BY s.start_time
    LIMIT 1;

    IF v_schedule_id IS NULL THEN
        RAISE EXCEPTION 'Doktor % tarihinde saat % için müsait değil.',
            to_char(NEW.appointment_date, 'DD.MM.YYYY'), to_char(NEW.appointment_time, 'HH24:MI');
    END IF;

    NEW.schedule_id := v_schedule_id;
    RETURN NEW;
END;
$$;

CREATE OR REPLACE TRIGGER trg_check_doctor_schedule
BEFORE INSERT OR UPDATE OF doctor_id, schedule_id, appointment_date, appointment_time, status_id
ON public.appointments
FOR EACH ROW EXECUTE FUNCTION public.fn_check_doctor_schedule();

-- ------------------------------------------------------------
-- 2. trg_check_appointment_conflict
-- Aynı doktora veya aynı hastaya çakışan aktif randevu verilmesini engeller.
-- İptal edilen randevular saati yeniden boşaltır.
-- Eş zamanlı kayıtlarda, doktorun ve hastanın o günü işlem bitene kadar
-- advisory lock ile kilitlenir; ikinci kayıt birincinin sonucunu görerek denetlenir.
-- Bu güvence READ COMMITTED (PostgreSQL ve Spring varsayılanı) içindir;
-- REPEATABLE READ ile randevu yazılmamalıdır.
-- ------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.fn_check_appointment_conflict()
RETURNS trigger
LANGUAGE plpgsql
SET search_path = public, pg_temp
AS $$
DECLARE
    v_cancelled_id bigint := fn_appointment_status_id('İptal Edildi');
    v_start        timestamp := NEW.appointment_date + NEW.appointment_time;
    v_slot         interval := make_interval(mins => fn_appointment_slot_minutes());
    v_same_doctor  boolean;
BEGIN
    IF NEW.status_id = v_cancelled_id THEN
        RETURN NEW;
    END IF;

    IF TG_OP = 'UPDATE'
       AND OLD.status_id <> v_cancelled_id
       AND (NEW.doctor_id, NEW.patient_id, NEW.appointment_date, NEW.appointment_time)
           IS NOT DISTINCT FROM
           (OLD.doctor_id, OLD.patient_id, OLD.appointment_date, OLD.appointment_time)
    THEN
        RETURN NEW;
    END IF;

    -- Kilit sırası hep aynıdır: önce doktor, sonra hasta.
    PERFORM pg_advisory_xact_lock(
        hashtextextended(format('appointment:doctor:%s:%s', NEW.doctor_id, NEW.appointment_date), 0));
    PERFORM pg_advisory_xact_lock(
        hashtextextended(format('appointment:patient:%s:%s', NEW.patient_id, NEW.appointment_date), 0));

    SELECT a.doctor_id = NEW.doctor_id INTO v_same_doctor
    FROM appointments a
    WHERE a.appointment_date = NEW.appointment_date
      AND (a.doctor_id = NEW.doctor_id OR a.patient_id = NEW.patient_id)
      AND a.appointment_id IS DISTINCT FROM NEW.appointment_id
      AND a.status_id <> v_cancelled_id
      AND a.appointment_date + a.appointment_time < v_start + v_slot
      AND v_start < a.appointment_date + a.appointment_time + v_slot
    ORDER BY a.doctor_id = NEW.doctor_id DESC
    LIMIT 1;

    IF v_same_doctor THEN
        RAISE EXCEPTION 'Doktorun bu saatte başka bir randevusu var.';
    ELSIF NOT v_same_doctor THEN
        RAISE EXCEPTION 'Hastanın bu saatte başka bir randevusu var.';
    END IF;
    RETURN NEW;
END;
$$;

CREATE OR REPLACE TRIGGER trg_check_appointment_conflict
BEFORE INSERT OR UPDATE OF doctor_id, patient_id, appointment_date, appointment_time, status_id
ON public.appointments
FOR EACH ROW EXECUTE FUNCTION public.fn_check_appointment_conflict();

-- ------------------------------------------------------------
-- 3. trg_check_appointment_date
-- Geçmişe yeni randevu verilmesini ve randevunun geçmişe taşınmasını engeller.
-- Geçmiş randevuların durumu değiştirilebilir.
-- ------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.fn_check_appointment_date()
RETURNS trigger
LANGUAGE plpgsql
SET search_path = public, pg_temp
AS $$
BEGIN
    IF TG_OP = 'UPDATE'
       AND (NEW.appointment_date, NEW.appointment_time)
           IS NOT DISTINCT FROM (OLD.appointment_date, OLD.appointment_time)
    THEN
        RETURN NEW;
    END IF;

    IF NEW.appointment_date + NEW.appointment_time < fn_hospital_now() THEN
        RAISE EXCEPTION 'Geçmiş bir tarihe randevu oluşturulamaz.';
    END IF;
    RETURN NEW;
END;
$$;

CREATE OR REPLACE TRIGGER trg_check_appointment_date
BEFORE INSERT OR UPDATE OF appointment_date, appointment_time
ON public.appointments
FOR EACH ROW EXECUTE FUNCTION public.fn_check_appointment_date();

-- ------------------------------------------------------------
-- 4. trg_update_appointment_status
-- Randevuya bağlı muayene kaydı eklendiğinde randevuyu "Tamamlandı" yapar.
-- medical_records tablosunda "tamamlandı" sütunu yoktur; kaydın eklenmesi
-- muayenenin tamamlanması sayılır.
-- ------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.fn_update_appointment_status()
RETURNS trigger
LANGUAGE plpgsql
SET search_path = public, pg_temp
AS $$
DECLARE
    v_appointment appointments%ROWTYPE;
BEGIN
    SELECT * INTO v_appointment
    FROM appointments
    WHERE appointment_id = NEW.appointment_id
    FOR UPDATE;

    IF (v_appointment.patient_id, v_appointment.doctor_id)
       IS DISTINCT FROM (NEW.patient_id, NEW.doctor_id) THEN
        RAISE EXCEPTION 'Muayene kaydındaki hasta veya doktor, randevudakiyle uyuşmuyor.';
    END IF;
    IF v_appointment.status_id = fn_appointment_status_id('İptal Edildi') THEN
        RAISE EXCEPTION 'İptal edilmiş randevu için muayene kaydı oluşturulamaz.';
    END IF;

    UPDATE appointments
    SET status_id = fn_appointment_status_id('Tamamlandı')
    WHERE appointment_id = NEW.appointment_id;
    RETURN NULL;
END;
$$;

CREATE OR REPLACE TRIGGER trg_update_appointment_status
AFTER INSERT OR UPDATE OF appointment_id, patient_id, doctor_id
ON public.medical_records
FOR EACH ROW
WHEN (NEW.appointment_id IS NOT NULL)
EXECUTE FUNCTION public.fn_update_appointment_status();

-- ------------------------------------------------------------
-- 5. trg_validate_prescription
-- Reçetedeki hasta ve doktorun, bağlı muayene kaydıyla aynı olmasını zorunlu kılar.
-- ------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.fn_validate_prescription()
RETURNS trigger
LANGUAGE plpgsql
SET search_path = public, pg_temp
AS $$
DECLARE
    v_patient_id bigint;
    v_doctor_id  bigint;
BEGIN
    SELECT patient_id, doctor_id INTO v_patient_id, v_doctor_id
    FROM medical_records
    WHERE record_id = NEW.record_id;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Reçetenin bağlanacağı muayene kaydı bulunamadı.';
    END IF;
    IF NEW.patient_id IS DISTINCT FROM v_patient_id THEN
        RAISE EXCEPTION 'Reçetedeki hasta, muayene kaydındaki hastayla uyuşmuyor.';
    END IF;
    IF NEW.doctor_id IS DISTINCT FROM v_doctor_id THEN
        RAISE EXCEPTION 'Reçetedeki doktor, muayene kaydındaki doktorla uyuşmuyor.';
    END IF;
    RETURN NEW;
END;
$$;

CREATE OR REPLACE TRIGGER trg_validate_prescription
BEFORE INSERT OR UPDATE OF record_id, patient_id, doctor_id
ON public.prescriptions
FOR EACH ROW EXECUTE FUNCTION public.fn_validate_prescription();

-- Smart Hospital: stored procedure'ler (PostgreSQL 14 ve üzeri)
-- Önce functions.sql ve triggers.sql çalıştırılmalıdır.
-- Son parametre (INOUT) oluşan kaydın kimliğini döndürür; çağırırken NULL verilir.
-- Prosedürler COMMIT yapmaz; işlemi çağıran taraf (@Transactional) yönetir.

-- 1. Yeni hasta kaydı oluşturur.
CREATE OR REPLACE PROCEDURE public.sp_register_patient(
    p_national_id text,
    p_first_name  text,
    p_last_name   text,
    p_birth_date  date,
    p_gender      text,
    p_phone       text,
    p_email       text,
    p_address     text,
    INOUT p_patient_id bigint DEFAULT NULL
)
LANGUAGE plpgsql
SET search_path = public, pg_temp
AS $$
BEGIN
    IF coalesce(trim(p_first_name), '') = '' OR coalesce(trim(p_last_name), '') = '' THEN
        RAISE EXCEPTION 'Hasta adı ve soyadı boş olamaz.';
    END IF;
    IF EXISTS (SELECT 1 FROM patients WHERE national_id = trim(p_national_id)) THEN
        RAISE EXCEPTION 'Bu T.C. kimlik numarasıyla kayıtlı bir hasta var.';
    END IF;

    INSERT INTO patients (national_id, first_name, last_name, birth_date, gender, phone, email, address)
    VALUES (trim(p_national_id), trim(p_first_name), trim(p_last_name), p_birth_date, p_gender,
            trim(p_phone), nullif(trim(p_email), ''), nullif(trim(p_address), ''))
    RETURNING patient_id INTO p_patient_id;
END;
$$;

-- 2. Randevu oluşturur. Tarih, çalışma saati ve çakışma denetimini
--    appointments tablosundaki trigger'lar yapar.
CREATE OR REPLACE PROCEDURE public.sp_create_appointment(
    p_patient_id       bigint,
    p_doctor_id        bigint,
    p_priority_id      bigint,
    p_appointment_date date,
    p_appointment_time time,
    p_reason           text,
    INOUT p_appointment_id bigint DEFAULT NULL
)
LANGUAGE plpgsql
SET search_path = public, pg_temp
AS $$
BEGIN
    IF p_appointment_date IS NULL OR p_appointment_time IS NULL THEN
        RAISE EXCEPTION 'Randevu tarihi ve saati zorunludur.';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM patients WHERE patient_id = p_patient_id) THEN
        RAISE EXCEPTION 'Hasta bulunamadı.';
    END IF;
    IF NOT EXISTS (SELECT 1
                   FROM doctors d
                   INNER JOIN users u ON u.user_id = d.user_id
                   WHERE d.doctor_id = p_doctor_id AND u.is_active) THEN
        RAISE EXCEPTION 'Doktor bulunamadı veya hesabı aktif değil.';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM appointment_priorities WHERE priority_id = p_priority_id) THEN
        RAISE EXCEPTION 'Randevu önceliği bulunamadı.';
    END IF;

    INSERT INTO appointments (patient_id, doctor_id, priority_id, status_id,
                              appointment_date, appointment_time, reason)
    VALUES (p_patient_id, p_doctor_id, p_priority_id, fn_appointment_status_id('Planlandı'),
            p_appointment_date, p_appointment_time, nullif(trim(p_reason), ''))
    RETURNING appointment_id INTO p_appointment_id;
END;
$$;

-- 3. Randevuyu silmeden iptal eder.
CREATE OR REPLACE PROCEDURE public.sp_cancel_appointment(p_appointment_id bigint)
LANGUAGE plpgsql
SET search_path = public, pg_temp
AS $$
DECLARE
    v_status_id    bigint;
    v_cancelled_id bigint := fn_appointment_status_id('İptal Edildi');
BEGIN
    SELECT status_id INTO v_status_id
    FROM appointments
    WHERE appointment_id = p_appointment_id
    FOR UPDATE;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Randevu bulunamadı.';
    ELSIF v_status_id = v_cancelled_id THEN
        RAISE EXCEPTION 'Randevu zaten iptal edilmiş.';
    ELSIF v_status_id = fn_appointment_status_id('Tamamlandı') THEN
        RAISE EXCEPTION 'Tamamlanmış randevu iptal edilemez.';
    END IF;

    UPDATE appointments SET status_id = v_cancelled_id WHERE appointment_id = p_appointment_id;
END;
$$;

-- 4. Muayene kaydı oluşturur. Randevu verilirse hasta ve doktor randevudan alınabilir;
--    randevusuz muayenede ikisi de zorunludur.
CREATE OR REPLACE PROCEDURE public.sp_create_medical_record(
    p_appointment_id     bigint,
    p_patient_id         bigint,
    p_doctor_id          bigint,
    p_symptoms           text,
    p_examination_notes  text,
    p_follow_up_required boolean,
    INOUT p_record_id bigint DEFAULT NULL
)
LANGUAGE plpgsql
SET search_path = public, pg_temp
AS $$
DECLARE
    v_patient_id bigint := p_patient_id;
    v_doctor_id  bigint := p_doctor_id;
BEGIN
    IF p_appointment_id IS NOT NULL THEN
        SELECT coalesce(p_patient_id, patient_id), coalesce(p_doctor_id, doctor_id)
        INTO v_patient_id, v_doctor_id
        FROM appointments
        WHERE appointment_id = p_appointment_id;

        IF NOT FOUND THEN
            RAISE EXCEPTION 'Randevu bulunamadı.';
        END IF;
        IF EXISTS (SELECT 1 FROM medical_records WHERE appointment_id = p_appointment_id) THEN
            RAISE EXCEPTION 'Bu randevu için muayene kaydı zaten var.';
        END IF;
    ELSIF p_patient_id IS NULL OR p_doctor_id IS NULL THEN
        RAISE EXCEPTION 'Randevusuz muayenede hasta ve doktor seçilmelidir.';
    END IF;

    INSERT INTO medical_records (patient_id, doctor_id, appointment_id, symptoms,
                                 examination_notes, follow_up_required)
    VALUES (v_patient_id, v_doctor_id, p_appointment_id, nullif(trim(p_symptoms), ''),
            nullif(trim(p_examination_notes), ''), coalesce(p_follow_up_required, false))
    RETURNING record_id INTO p_record_id;
END;
$$;

-- 5. Reçeteyi ve ilaç satırlarını tek işlemde oluşturur.
--    p_items örneği: [{"medication_id":1,"dosage":"500 mg","frequency":"Günde 2 kez",
--                      "duration_days":7,"instructions":"Tok karnına"}]
CREATE OR REPLACE PROCEDURE public.sp_create_prescription(
    p_record_id bigint,
    p_notes     text,
    p_items     jsonb,
    INOUT p_prescription_id bigint DEFAULT NULL
)
LANGUAGE plpgsql
SET search_path = public, pg_temp
AS $$
DECLARE
    v_patient_id bigint;
    v_doctor_id  bigint;
BEGIN
    SELECT patient_id, doctor_id INTO v_patient_id, v_doctor_id
    FROM medical_records
    WHERE record_id = p_record_id;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Muayene kaydı bulunamadı.';
    END IF;
    IF p_items IS NULL OR jsonb_typeof(p_items) <> 'array' OR p_items = '[]'::jsonb THEN
        RAISE EXCEPTION 'Reçetede en az bir ilaç olmalıdır.';
    END IF;

    INSERT INTO prescriptions (record_id, patient_id, doctor_id, notes)
    VALUES (p_record_id, v_patient_id, v_doctor_id, nullif(trim(p_notes), ''))
    RETURNING prescription_id INTO p_prescription_id;

    INSERT INTO prescription_items (prescription_id, medication_id, dosage, frequency,
                                    duration_days, instructions)
    SELECT p_prescription_id, i.medication_id, i.dosage, i.frequency, i.duration_days, i.instructions
    FROM jsonb_to_recordset(p_items) AS i(
        medication_id bigint, dosage text, frequency text, duration_days smallint, instructions text);
END;
$$;

COMMIT;
