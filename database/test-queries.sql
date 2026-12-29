-- Smart Hospital: trigger ve stored procedure denemeleri
-- Her şey tek işlem içinde çalışır ve sonda ROLLBACK ile geri alınır; veri kalmaz.
-- (Sequence sayaçları geri alınmaz, bu yüzden sonraki kimliklerde boşluk olabilir.)
-- Çalıştırma: psql -d smart_hospital -v ON_ERROR_STOP=1 -f test-queries.sql
\set QUIET on
BEGIN;
SET LOCAL client_min_messages = warning;

CREATE TEMP TABLE test_results (
    test_no serial, object_name text, scenario text, expected text, actual text
) ON COMMIT DROP;
CREATE TEMP TABLE ctx (key text PRIMARY KEY, id bigint) ON COMMIT DROP;

CREATE FUNCTION pg_temp.id_of(p_key text) RETURNS bigint
LANGUAGE sql AS $$ SELECT id FROM pg_temp.ctx WHERE key = p_key $$;

-- Hata beklenen denemeler: komutu çalıştırır, gelen hata mesajını kaydeder.
CREATE FUNCTION pg_temp.expect_error(p_object text, p_scenario text, p_sql text, p_expected text)
RETURNS void LANGUAGE plpgsql AS $$
BEGIN
    BEGIN
        EXECUTE p_sql;
        INSERT INTO pg_temp.test_results (object_name, scenario, expected, actual)
        VALUES (p_object, p_scenario, p_expected, 'Hata oluşmadı');
    EXCEPTION WHEN OTHERS THEN
        INSERT INTO pg_temp.test_results (object_name, scenario, expected, actual)
        VALUES (p_object, p_scenario, p_expected, SQLERRM);
    END;
END;
$$;

-- Değer beklenen denemeler.
CREATE FUNCTION pg_temp.expect_value(p_object text, p_scenario text, p_actual text, p_expected text)
RETURNS void LANGUAGE sql AS $$
    INSERT INTO pg_temp.test_results (object_name, scenario, expected, actual)
    VALUES (p_object, p_scenario, p_expected, coalesce(p_actual, 'NULL'))
$$;

CREATE FUNCTION pg_temp.status_of(p_key text) RETURNS text LANGUAGE sql AS $$
    SELECT s.status_name
    FROM public.randevular a
    INNER JOIN public.randevu_durumlari s ON s.status_id = a.status_id
    WHERE a.appointment_id = pg_temp.id_of(p_key)
$$;

-- Ara satırlar gizlenir, yalnızca sonuç tablosu gösterilir
\o /dev/null

-- Geçici test verisi
DO $$
DECLARE
    v_id  bigint;
    v_dep bigint;
    i     integer;
BEGIN
    INSERT INTO bolumler (department_name) VALUES ('TEST Bölümü') RETURNING department_id INTO v_dep;
    FOR i IN 1..2 LOOP
        INSERT INTO kullanicilar (username, password_hash, email)
        VALUES ('test_doktor_' || i, 'TEST', 'test_doktor_' || i || '@example.invalid')
        RETURNING user_id INTO v_id;
        INSERT INTO doktorlar (department_id, user_id, first_name, last_name, specialization)
        VALUES (v_dep, v_id, 'Test', 'Doktor ' || i, 'Test') RETURNING doctor_id INTO v_id;
        INSERT INTO ctx VALUES ('doctor' || i, v_id);
        INSERT INTO doktor_calisma_saatleri (doctor_id, work_date, start_time, end_time, is_available)
        VALUES (v_id, CURRENT_DATE + 7, '09:00', '12:00', true),
               (v_id, CURRENT_DATE + 8, '09:00', '12:00', false);
    END LOOP;
    INSERT INTO ilaclar (medication_name, active_ingredient, dosage_form)
    VALUES ('TEST İlacı', 'Test', 'Tablet') RETURNING medication_id INTO v_id;
    INSERT INTO ctx VALUES ('medication', v_id);
    INSERT INTO ctx SELECT 'priority', min(priority_id) FROM randevu_oncelikleri;
END;
$$;

-- ---------- sp_register_patient ----------
DO $$
DECLARE v_id bigint;
BEGIN
    CALL sp_register_patient('99999999901', 'Test', 'Hasta 1', DATE '1990-01-01', 'Kadın', '5550000001', '', NULL, v_id);
    INSERT INTO ctx VALUES ('patient1', v_id);
    v_id := NULL;
    CALL sp_register_patient('99999999902', 'Test', 'Hasta 2', DATE '1985-05-05', 'Erkek', '5550000002', NULL, NULL, v_id);
    INSERT INTO ctx VALUES ('patient2', v_id);
END;
$$;
SELECT pg_temp.expect_value('sp_register_patient', 'Geçerli hasta kaydı',
    (SELECT first_name || ' ' || last_name FROM hastalar WHERE patient_id = pg_temp.id_of('patient1')), 'Test Hasta 1');
SELECT pg_temp.expect_error('sp_register_patient', 'Aynı T.C. kimlik numarası',
    $q$CALL sp_register_patient('99999999901','A','B',DATE '1990-01-01','Erkek','1',NULL,NULL,NULL)$q$,
    'Bu T.C. kimlik numarasıyla kayıtlı bir hasta var.');

-- ---------- sp_create_appointment ve randevu trigger'ları ----------
DO $$
DECLARE v_id bigint;
BEGIN
    CALL sp_create_appointment(pg_temp.id_of('patient1'), pg_temp.id_of('doctor1'), pg_temp.id_of('priority'),
                               CURRENT_DATE + 7, TIME '09:00', 'Test', v_id);
    INSERT INTO ctx VALUES ('appointment1', v_id);
END;
$$;
SELECT pg_temp.expect_value('sp_create_appointment', 'Uygun saate randevu', pg_temp.status_of('appointment1'), 'Planlandı');
SELECT pg_temp.expect_value('trg_check_doctor_schedule', 'Çalışma aralığı otomatik bağlanır',
    (SELECT (schedule_id IS NOT NULL)::text FROM randevular WHERE appointment_id = pg_temp.id_of('appointment1')), 'true');
SELECT pg_temp.expect_error('sp_create_appointment', 'Olmayan hasta',
    $q$CALL sp_create_appointment(-1, pg_temp.id_of('doctor1'), pg_temp.id_of('priority'), CURRENT_DATE + 7, TIME '10:00', NULL, NULL)$q$,
    'Hasta bulunamadı.');
SELECT pg_temp.expect_error('trg_check_doctor_schedule', 'Mesai dışı saat',
    $q$CALL sp_create_appointment(pg_temp.id_of('patient1'), pg_temp.id_of('doctor1'), pg_temp.id_of('priority'), CURRENT_DATE + 7, TIME '15:00', NULL, NULL)$q$,
    'Doktor ' || to_char(CURRENT_DATE + 7, 'DD.MM.YYYY') || ' tarihinde saat 15:00 için müsait değil.');
SELECT pg_temp.expect_error('trg_check_doctor_schedule', 'Randevu mesai bitimini aşıyor',
    $q$CALL sp_create_appointment(pg_temp.id_of('patient1'), pg_temp.id_of('doctor1'), pg_temp.id_of('priority'), CURRENT_DATE + 7, TIME '11:45', NULL, NULL)$q$,
    'Doktor ' || to_char(CURRENT_DATE + 7, 'DD.MM.YYYY') || ' tarihinde saat 11:45 için müsait değil.');
SELECT pg_temp.expect_error('trg_check_doctor_schedule', 'Doktor o gün müsait değil',
    $q$CALL sp_create_appointment(pg_temp.id_of('patient1'), pg_temp.id_of('doctor1'), pg_temp.id_of('priority'), CURRENT_DATE + 8, TIME '09:00', NULL, NULL)$q$,
    'Doktor ' || to_char(CURRENT_DATE + 8, 'DD.MM.YYYY') || ' tarihinde saat 09:00 için müsait değil.');
SELECT pg_temp.expect_error('trg_check_appointment_conflict', 'Doktorun saati dolu',
    $q$CALL sp_create_appointment(pg_temp.id_of('patient2'), pg_temp.id_of('doctor1'), pg_temp.id_of('priority'), CURRENT_DATE + 7, TIME '09:15', NULL, NULL)$q$,
    'Doktorun bu saatte başka bir randevusu var.');
SELECT pg_temp.expect_error('trg_check_appointment_conflict', 'Hastanın saati dolu',
    $q$CALL sp_create_appointment(pg_temp.id_of('patient1'), pg_temp.id_of('doctor2'), pg_temp.id_of('priority'), CURRENT_DATE + 7, TIME '09:15', NULL, NULL)$q$,
    'Hastanın bu saatte başka bir randevusu var.');
SELECT pg_temp.expect_error('trg_check_appointment_date', 'Geçmiş tarih',
    $q$CALL sp_create_appointment(pg_temp.id_of('patient1'), pg_temp.id_of('doctor1'), pg_temp.id_of('priority'), CURRENT_DATE - 1, TIME '09:00', NULL, NULL)$q$,
    'Geçmiş bir tarihe randevu oluşturulamaz.');

-- ---------- sp_cancel_appointment ----------
DO $$
DECLARE v_id bigint;
BEGIN
    CALL sp_cancel_appointment(pg_temp.id_of('appointment1'));
    CALL sp_create_appointment(pg_temp.id_of('patient2'), pg_temp.id_of('doctor1'), pg_temp.id_of('priority'),
                               CURRENT_DATE + 7, TIME '09:00', NULL, v_id);
    INSERT INTO ctx VALUES ('appointment2', v_id);
END;
$$;
SELECT pg_temp.expect_value('sp_cancel_appointment', 'Randevu iptali', pg_temp.status_of('appointment1'), 'İptal Edildi');
SELECT pg_temp.expect_value('trg_check_appointment_conflict', 'İptal edilen saat yeniden verilir', pg_temp.status_of('appointment2'), 'Planlandı');
SELECT pg_temp.expect_error('sp_cancel_appointment', 'İkinci kez iptal',
    $q$CALL sp_cancel_appointment(pg_temp.id_of('appointment1'))$q$, 'Randevu zaten iptal edilmiş.');
SELECT pg_temp.expect_error('trg_check_appointment_conflict', 'Dolu saate iptali geri alma',
    $q$UPDATE randevular SET status_id = fn_appointment_status_id('Planlandı') WHERE appointment_id = pg_temp.id_of('appointment1')$q$,
    'Doktorun bu saatte başka bir randevusu var.');

-- ---------- sp_create_medical_record ve trg_update_appointment_status ----------
SELECT pg_temp.expect_error('trg_update_appointment_status', 'İptal edilmiş randevuya muayene',
    $q$CALL sp_create_medical_record(pg_temp.id_of('appointment1'), NULL, NULL, NULL, NULL, false, NULL)$q$,
    'İptal edilmiş randevu için muayene kaydı oluşturulamaz.');
SELECT pg_temp.expect_error('trg_update_appointment_status', 'Randevudan farklı hasta',
    $q$CALL sp_create_medical_record(pg_temp.id_of('appointment2'), pg_temp.id_of('patient1'), NULL, NULL, NULL, false, NULL)$q$,
    'Muayene kaydındaki hasta veya doktor, randevudakiyle uyuşmuyor.');
DO $$
DECLARE v_id bigint;
BEGIN
    CALL sp_create_medical_record(pg_temp.id_of('appointment2'), NULL, NULL, 'Baş ağrısı', 'Test notu', true, v_id);
    INSERT INTO ctx VALUES ('record', v_id);
END;
$$;
SELECT pg_temp.expect_value('sp_create_medical_record', 'Hasta randevudan alınır',
    (SELECT (patient_id = pg_temp.id_of('patient2'))::text FROM muayene_kayitlari WHERE record_id = pg_temp.id_of('record')), 'true');
SELECT pg_temp.expect_value('trg_update_appointment_status', 'Randevu tamamlanır', pg_temp.status_of('appointment2'), 'Tamamlandı');
SELECT pg_temp.expect_error('sp_cancel_appointment', 'Tamamlanmış randevu iptali',
    $q$CALL sp_cancel_appointment(pg_temp.id_of('appointment2'))$q$, 'Tamamlanmış randevu iptal edilemez.');

-- ---------- sp_create_prescription ve trg_validate_prescription ----------
DO $$
DECLARE v_id bigint;
BEGIN
    CALL sp_create_prescription(pg_temp.id_of('record'), 'Test',
        jsonb_build_array(jsonb_build_object('medication_id', pg_temp.id_of('medication'), 'dosage', '500 mg',
            'frequency', 'Günde 2 kez', 'duration_days', 7, 'instructions', 'Tok karnına')), v_id);
    INSERT INTO ctx VALUES ('prescription', v_id);
END;
$$;
SELECT pg_temp.expect_value('sp_create_prescription', 'Reçete ve ilaç satırı',
    (SELECT count(*)::text FROM recete_kalemleri WHERE prescription_id = pg_temp.id_of('prescription')), '1');
SELECT pg_temp.expect_error('sp_create_prescription', 'İlaçsız reçete',
    $q$CALL sp_create_prescription(pg_temp.id_of('record'), NULL, '[]'::jsonb, NULL)$q$, 'Reçetede en az bir ilaç olmalıdır.');
SELECT pg_temp.expect_error('trg_validate_prescription', 'Muayeneden farklı hasta',
    $q$INSERT INTO receteler (record_id, patient_id, doctor_id) VALUES (pg_temp.id_of('record'), pg_temp.id_of('patient1'), pg_temp.id_of('doctor1'))$q$,
    'Reçetedeki hasta, muayene kaydındaki hastayla uyuşmuyor.');
SELECT pg_temp.expect_error('trg_validate_prescription', 'Muayeneden farklı doktor',
    $q$INSERT INTO receteler (record_id, patient_id, doctor_id) VALUES (pg_temp.id_of('record'), pg_temp.id_of('patient2'), pg_temp.id_of('doctor2'))$q$,
    'Reçetedeki doktor, muayene kaydındaki doktorla uyuşmuyor.');

-- Çalışma kaydının silinmesi randevuyu bozmaz (FK: ON DELETE SET NULL)
DELETE FROM doktor_calisma_saatleri WHERE doctor_id = pg_temp.id_of('doctor1');
SELECT pg_temp.expect_value('trg_check_doctor_schedule', 'Çalışma kaydı silinebilir',
    (SELECT (schedule_id IS NULL)::text FROM randevular WHERE appointment_id = pg_temp.id_of('appointment2')), 'true');

\o
SELECT test_no AS no, object_name AS nesne, scenario AS deneme, expected AS beklenen, actual AS gerceklesen,
       CASE WHEN expected = actual THEN 'GEÇTİ' ELSE 'KALDI' END AS sonuc
FROM test_results ORDER BY test_no;

ROLLBACK;
