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
    FROM randevu_durumlari
    WHERE status_name = p_status_name;

    IF v_status_id IS NULL THEN
        RAISE EXCEPTION 'Randevu durumu tanımlı değil: %', p_status_name;
    END IF;
    RETURN v_status_id;
END;
$$;
