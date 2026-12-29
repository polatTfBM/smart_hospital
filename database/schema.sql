-- Smart Hospital: tablolar (21 tablo; CHECK kısıtları tablo tanımının içindedir)
-- Çalışan veritabanının sistem kataloğundan (pg_dump --schema-only) üretilmiştir.
-- UYARI: Yalnızca BOŞ bir veritabanına kurulum içindir; var olan smart_hospital veritabanında çalıştırmayın.
-- Boş veritabanına kurulum sırası: schema.sql -> constraints.sql -> migrations/V001, V002 -> functions.sql
--   -> triggers.sql -> procedures.sql -> views.sql -> indexes.sql
-- V003, V004, V005 ve V006 geçişlerinin sonucu bu dosyalarda zaten vardır, yeniden çalıştırılmaz.
BEGIN;

CREATE TABLE public.roller (
    role_id bigint GENERATED ALWAYS AS IDENTITY NOT NULL,
    role_name character varying(30) NOT NULL
);

CREATE TABLE public.kullanicilar (
    user_id bigint GENERATED ALWAYS AS IDENTITY NOT NULL,
    username character varying(50) NOT NULL,
    password_hash text NOT NULL,
    email character varying(120) NOT NULL,
    is_active boolean DEFAULT true NOT NULL,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);

CREATE TABLE public.kullanici_rolleri (
    user_id bigint NOT NULL,
    role_id bigint NOT NULL
);

CREATE TABLE public.bolumler (
    department_id bigint GENERATED ALWAYS AS IDENTITY NOT NULL,
    department_name character varying(100) NOT NULL,
    description text
);

CREATE TABLE public.doktorlar (
    doctor_id bigint GENERATED ALWAYS AS IDENTITY NOT NULL,
    department_id bigint NOT NULL,
    user_id bigint NOT NULL,
    first_name character varying(50) NOT NULL,
    last_name character varying(50) NOT NULL,
    specialization character varying(100) NOT NULL,
    phone character varying(20)
);

CREATE TABLE public.doktor_calisma_saatleri (
    schedule_id bigint GENERATED ALWAYS AS IDENTITY NOT NULL,
    doctor_id bigint NOT NULL,
    work_date date NOT NULL,
    start_time time without time zone NOT NULL,
    end_time time without time zone NOT NULL,
    is_available boolean DEFAULT true NOT NULL,
    CONSTRAINT chk_schedules_time CHECK ((end_time > start_time))
);

CREATE TABLE public.hastalar (
    patient_id bigint GENERATED ALWAYS AS IDENTITY NOT NULL,
    national_id character varying(11) NOT NULL,
    first_name character varying(50) NOT NULL,
    last_name character varying(50) NOT NULL,
    birth_date date NOT NULL,
    gender character varying(15) NOT NULL,
    phone character varying(20) NOT NULL,
    email character varying(120),
    address text,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    user_id bigint,
    CONSTRAINT chk_patients_birth_date CHECK ((birth_date <= CURRENT_DATE)),
    CONSTRAINT chk_patients_gender CHECK (((gender)::text = ANY (ARRAY[('Erkek'::character varying)::text, ('Kadın'::character varying)::text, ('Diğer'::character varying)::text]))),
    CONSTRAINT chk_patients_national_id CHECK (((national_id)::text ~ '^[0-9]{11}$'::text))
);

CREATE TABLE public.randevu_oncelikleri (
    priority_id bigint GENERATED ALWAYS AS IDENTITY NOT NULL,
    priority_name character varying(30) NOT NULL,
    priority_level smallint NOT NULL,
    description text,
    CONSTRAINT chk_priority_level CHECK (((priority_level >= 1) AND (priority_level <= 5)))
);

CREATE TABLE public.randevu_durumlari (
    status_id bigint GENERATED ALWAYS AS IDENTITY NOT NULL,
    status_name character varying(30) NOT NULL
);

CREATE TABLE public.randevular (
    appointment_id bigint GENERATED ALWAYS AS IDENTITY NOT NULL,
    patient_id bigint NOT NULL,
    doctor_id bigint NOT NULL,
    schedule_id bigint,
    priority_id bigint NOT NULL,
    status_id bigint NOT NULL,
    appointment_date date NOT NULL,
    appointment_time time without time zone NOT NULL,
    reason text,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL
);

CREATE TABLE public.muayene_kayitlari (
    record_id bigint GENERATED ALWAYS AS IDENTITY NOT NULL,
    patient_id bigint NOT NULL,
    doctor_id bigint NOT NULL,
    appointment_id bigint,
    examination_date timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    symptoms text,
    examination_notes text,
    follow_up_required boolean DEFAULT false NOT NULL
);

CREATE TABLE public.tanilar (
    diagnosis_id bigint GENERATED ALWAYS AS IDENTITY NOT NULL,
    diagnosis_code character varying(30) NOT NULL,
    diagnosis_name character varying(150) NOT NULL,
    description text
);

CREATE TABLE public.muayene_tanilari (
    record_id bigint NOT NULL,
    diagnosis_id bigint NOT NULL,
    notes text
);

CREATE TABLE public.tetkikler (
    examination_id bigint GENERATED ALWAYS AS IDENTITY NOT NULL,
    examination_name character varying(120) NOT NULL,
    examination_type character varying(50) NOT NULL,
    description text
);

CREATE TABLE public.tetkik_sonuclari (
    result_id bigint GENERATED ALWAYS AS IDENTITY NOT NULL,
    examination_id bigint NOT NULL,
    record_id bigint NOT NULL,
    result_value text NOT NULL,
    result_date timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    notes text
);

CREATE TABLE public.ilaclar (
    medication_id bigint GENERATED ALWAYS AS IDENTITY NOT NULL,
    medication_name character varying(150) NOT NULL,
    active_ingredient character varying(150) NOT NULL,
    dosage_form character varying(50) NOT NULL,
    description text
);

CREATE TABLE public.receteler (
    prescription_id bigint GENERATED ALWAYS AS IDENTITY NOT NULL,
    record_id bigint NOT NULL,
    patient_id bigint NOT NULL,
    doctor_id bigint NOT NULL,
    prescription_date timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    notes text
);

CREATE TABLE public.recete_kalemleri (
    prescription_item_id bigint GENERATED ALWAYS AS IDENTITY NOT NULL,
    prescription_id bigint NOT NULL,
    medication_id bigint NOT NULL,
    dosage character varying(50) NOT NULL,
    frequency character varying(50) NOT NULL,
    duration_days smallint NOT NULL,
    instructions text,
    CONSTRAINT chk_pi_duration CHECK ((duration_days > 0))
);

CREATE TABLE public.ilac_kullanim_kayitlari (
    log_id bigint GENERATED ALWAYS AS IDENTITY NOT NULL,
    prescription_item_id bigint NOT NULL,
    taken_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    status character varying(20) NOT NULL,
    notes text,
    CONSTRAINT chk_med_logs_status CHECK (((status)::text = ANY (ARRAY[('Alındı'::character varying)::text, ('Atlandı'::character varying)::text])))
);

CREATE TABLE public.sikayet_basvurulari (
    request_id bigint GENERATED BY DEFAULT AS IDENTITY NOT NULL,
    patient_id bigint NOT NULL,
    suggested_department_id bigint,
    appointment_id bigint,
    resolved_by bigint,
    complaint text NOT NULL,
    severity character varying(10) NOT NULL,
    duration_days integer NOT NULL,
    urgency character varying(10) NOT NULL,
    evaluation text NOT NULL,
    status character varying(15) DEFAULT 'Bekliyor'::character varying NOT NULL,
    resolution_note text,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    resolved_at timestamp without time zone,
    CONSTRAINT chk_triage_duration CHECK ((duration_days >= 0)),
    CONSTRAINT chk_triage_resolved CHECK ((((status)::text = 'Bekliyor'::text) = (resolved_at IS NULL))),
    CONSTRAINT chk_triage_severity CHECK (((severity)::text = ANY (ARRAY[('Hafif'::character varying)::text, ('Orta'::character varying)::text, ('Şiddetli'::character varying)::text]))),
    CONSTRAINT chk_triage_status CHECK (((status)::text = ANY (ARRAY[('Bekliyor'::character varying)::text, ('Yönlendirildi'::character varying)::text, ('Kapatıldı'::character varying)::text]))),
    CONSTRAINT chk_triage_urgency CHECK (((urgency)::text = ANY (ARRAY[('Acil'::character varying)::text, ('Ciddi'::character varying)::text, ('Belirsiz'::character varying)::text])))
);

CREATE TABLE public.hasta_etkinlestirme_kodlari (
    code_id bigint GENERATED ALWAYS AS IDENTITY NOT NULL,
    patient_id bigint NOT NULL,
    code_hash text NOT NULL,
    created_by bigint,
    created_at timestamp without time zone DEFAULT CURRENT_TIMESTAMP NOT NULL,
    expires_at timestamp without time zone NOT NULL,
    used_at timestamp without time zone,
    failed_attempts integer DEFAULT 0 NOT NULL,
    CONSTRAINT chk_activation_attempts CHECK (((failed_attempts >= 0) AND (failed_attempts <= 5)))
);

COMMIT;
