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
    IF EXISTS (SELECT 1 FROM hastalar WHERE national_id = trim(p_national_id)) THEN
        RAISE EXCEPTION 'Bu T.C. kimlik numarasıyla kayıtlı bir hasta var.';
    END IF;

    INSERT INTO hastalar (national_id, first_name, last_name, birth_date, gender, phone, email, address)
    VALUES (trim(p_national_id), trim(p_first_name), trim(p_last_name), p_birth_date, p_gender,
            trim(p_phone), nullif(trim(p_email), ''), nullif(trim(p_address), ''))
    RETURNING patient_id INTO p_patient_id;
END;
$$;

-- 2. Randevu oluşturur. Tarih, çalışma saati ve çakışma denetimini
--    randevular tablosundaki trigger'lar yapar.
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
    IF NOT EXISTS (SELECT 1 FROM hastalar WHERE patient_id = p_patient_id) THEN
        RAISE EXCEPTION 'Hasta bulunamadı.';
    END IF;
    IF NOT EXISTS (SELECT 1
                   FROM doktorlar d
                   INNER JOIN kullanicilar u ON u.user_id = d.user_id
                   WHERE d.doctor_id = p_doctor_id AND u.is_active) THEN
        RAISE EXCEPTION 'Doktor bulunamadı veya hesabı aktif değil.';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM randevu_oncelikleri WHERE priority_id = p_priority_id) THEN
        RAISE EXCEPTION 'Randevu önceliği bulunamadı.';
    END IF;

    INSERT INTO randevular (patient_id, doctor_id, priority_id, status_id,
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
    FROM randevular
    WHERE appointment_id = p_appointment_id
    FOR UPDATE;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Randevu bulunamadı.';
    ELSIF v_status_id = v_cancelled_id THEN
        RAISE EXCEPTION 'Randevu zaten iptal edilmiş.';
    ELSIF v_status_id = fn_appointment_status_id('Tamamlandı') THEN
        RAISE EXCEPTION 'Tamamlanmış randevu iptal edilemez.';
    END IF;

    UPDATE randevular SET status_id = v_cancelled_id WHERE appointment_id = p_appointment_id;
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
        FROM randevular
        WHERE appointment_id = p_appointment_id;

        IF NOT FOUND THEN
            RAISE EXCEPTION 'Randevu bulunamadı.';
        END IF;
        IF EXISTS (SELECT 1 FROM muayene_kayitlari WHERE appointment_id = p_appointment_id) THEN
            RAISE EXCEPTION 'Bu randevu için muayene kaydı zaten var.';
        END IF;
    ELSIF p_patient_id IS NULL OR p_doctor_id IS NULL THEN
        RAISE EXCEPTION 'Randevusuz muayenede hasta ve doktor seçilmelidir.';
    END IF;

    INSERT INTO muayene_kayitlari (patient_id, doctor_id, appointment_id, symptoms,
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
    FROM muayene_kayitlari
    WHERE record_id = p_record_id;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Muayene kaydı bulunamadı.';
    END IF;
    IF p_items IS NULL OR jsonb_typeof(p_items) <> 'array' OR p_items = '[]'::jsonb THEN
        RAISE EXCEPTION 'Reçetede en az bir ilaç olmalıdır.';
    END IF;

    INSERT INTO receteler (record_id, patient_id, doctor_id, notes)
    VALUES (p_record_id, v_patient_id, v_doctor_id, nullif(trim(p_notes), ''))
    RETURNING prescription_id INTO p_prescription_id;

    INSERT INTO recete_kalemleri (prescription_id, medication_id, dosage, frequency,
                                    duration_days, instructions)
    SELECT p_prescription_id, i.medication_id, i.dosage, i.frequency, i.duration_days, i.instructions
    FROM jsonb_to_recordset(p_items) AS i(
        medication_id bigint, dosage text, frequency text, duration_days smallint, instructions text);
END;
$$;
