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
    FROM doktor_calisma_saatleri s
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
ON public.randevular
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
    FROM randevular a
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
ON public.randevular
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
ON public.randevular
FOR EACH ROW EXECUTE FUNCTION public.fn_check_appointment_date();

-- ------------------------------------------------------------
-- 4. trg_update_appointment_status
-- Randevuya bağlı muayene kaydı eklendiğinde randevuyu "Tamamlandı" yapar.
-- muayene_kayitlari tablosunda "tamamlandı" sütunu yoktur; kaydın eklenmesi
-- muayenenin tamamlanması sayılır.
-- ------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.fn_update_appointment_status()
RETURNS trigger
LANGUAGE plpgsql
SET search_path = public, pg_temp
AS $$
DECLARE
    v_appointment randevular%ROWTYPE;
BEGIN
    SELECT * INTO v_appointment
    FROM randevular
    WHERE appointment_id = NEW.appointment_id
    FOR UPDATE;

    IF (v_appointment.patient_id, v_appointment.doctor_id)
       IS DISTINCT FROM (NEW.patient_id, NEW.doctor_id) THEN
        RAISE EXCEPTION 'Muayene kaydındaki hasta veya doktor, randevudakiyle uyuşmuyor.';
    END IF;
    IF v_appointment.status_id = fn_appointment_status_id('İptal Edildi') THEN
        RAISE EXCEPTION 'İptal edilmiş randevu için muayene kaydı oluşturulamaz.';
    END IF;

    UPDATE randevular
    SET status_id = fn_appointment_status_id('Tamamlandı')
    WHERE appointment_id = NEW.appointment_id;
    RETURN NULL;
END;
$$;

CREATE OR REPLACE TRIGGER trg_update_appointment_status
AFTER INSERT OR UPDATE OF appointment_id, patient_id, doctor_id
ON public.muayene_kayitlari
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
    FROM muayene_kayitlari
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
ON public.receteler
FOR EACH ROW EXECUTE FUNCTION public.fn_validate_prescription();
