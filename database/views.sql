-- Smart Hospital: view'lar (PostgreSQL 14 ve üzeri)
-- Önce functions.sql çalıştırılmalıdır. Tabloları ve verileri değiştirmez, tekrar çalıştırılabilir.
-- Gizlilik: view'larda kimlik numarası, telefon, adres ve parola özeti bilerek yer almaz.
-- Çalıştırma: psql -d smart_hospital -v ON_ERROR_STOP=1 -f views.sql
BEGIN;

-- 1. Randevuların hasta, doktor, bölüm, öncelik ve durum adlarıyla okunabilir hâli.
CREATE OR REPLACE VIEW public.vw_appointment_details AS
SELECT a.appointment_id,
       a.appointment_date,
       a.appointment_time,
       a.patient_id,
       p.first_name || ' ' || p.last_name AS patient_name,
       a.doctor_id,
       d.first_name || ' ' || d.last_name AS doctor_name,
       dep.department_id,
       dep.department_name,
       pr.priority_name,
       pr.priority_level,
       st.status_name,
       a.reason,
       a.created_at
FROM public.randevular a
INNER JOIN public.hastalar p                ON p.patient_id = a.patient_id
INNER JOIN public.doktorlar d                 ON d.doctor_id = a.doctor_id
INNER JOIN public.bolumler dep           ON dep.department_id = d.department_id
INNER JOIN public.randevu_oncelikleri pr ON pr.priority_id = a.priority_id
INNER JOIN public.randevu_durumlari st   ON st.status_id = a.status_id;

-- 2. Doktorların iş yükü. LEFT JOIN sayesinde randevusu olmayan doktor da sıfırla görünür.
CREATE OR REPLACE VIEW public.vw_doctor_workload AS
SELECT d.doctor_id,
       d.first_name || ' ' || d.last_name AS doctor_name,
       dep.department_name,
       count(a.appointment_id) FILTER (WHERE st.status_name <> 'İptal Edildi')               AS active_appointments,
       count(a.appointment_id) FILTER (WHERE st.status_name = 'Tamamlandı')                  AS completed_appointments,
       count(a.appointment_id) FILTER (WHERE st.status_name = 'İptal Edildi')                AS cancelled_appointments,
       count(DISTINCT a.patient_id) FILTER (WHERE st.status_name <> 'İptal Edildi')          AS distinct_patients
FROM public.doktorlar d
INNER JOIN public.bolumler dep          ON dep.department_id = d.department_id
LEFT JOIN public.randevular a            ON a.doctor_id = d.doctor_id
LEFT JOIN public.randevu_durumlari st   ON st.status_id = a.status_id
GROUP BY d.doctor_id, d.first_name, d.last_name, dep.department_name;

-- 3. Bölümlerin doktor ve randevu sayıları. Doktoru olmayan bölüm de listelenir.
CREATE OR REPLACE VIEW public.vw_department_workload AS
SELECT dep.department_id,
       dep.department_name,
       count(DISTINCT d.doctor_id)                                             AS doctor_count,
       count(a.appointment_id) FILTER (WHERE st.status_name <> 'İptal Edildi') AS active_appointments,
       count(a.appointment_id) FILTER (WHERE st.status_name = 'İptal Edildi')  AS cancelled_appointments
FROM public.bolumler dep
LEFT JOIN public.doktorlar d               ON d.department_id = dep.department_id
LEFT JOIN public.randevular a          ON a.doctor_id = d.doctor_id
LEFT JOIN public.randevu_durumlari st ON st.status_id = a.status_id
GROUP BY dep.department_id, dep.department_name;

-- 4. Hastanın muayene geçmişi. Bir muayenenin bütün tanıları tek satırda birleştirilir.
CREATE OR REPLACE VIEW public.vw_patient_medical_history AS
SELECT m.record_id,
       m.examination_date,
       m.patient_id,
       p.first_name || ' ' || p.last_name AS patient_name,
       m.doctor_id,
       d.first_name || ' ' || d.last_name AS doctor_name,
       dep.department_name,
       m.symptoms,
       m.examination_notes,
       m.follow_up_required,
       (SELECT string_agg(dg.diagnosis_code || ' ' || dg.diagnosis_name, ', ' ORDER BY dg.diagnosis_code)
        FROM public.muayene_tanilari mrd
        INNER JOIN public.tanilar dg ON dg.diagnosis_id = mrd.diagnosis_id
        WHERE mrd.record_id = m.record_id) AS diagnoses
FROM public.muayene_kayitlari m
INNER JOIN public.hastalar p      ON p.patient_id = m.patient_id
INNER JOIN public.doktorlar d       ON d.doctor_id = m.doctor_id
INNER JOIN public.bolumler dep ON dep.department_id = d.department_id;

-- 5. Reçeteler ve ilaç kalemleri; her ilaç kalemi bir satırdır.
CREATE OR REPLACE VIEW public.vw_prescription_details AS
SELECT rx.prescription_id,
       rx.prescription_date,
       rx.patient_id,
       p.first_name || ' ' || p.last_name AS patient_name,
       rx.doctor_id,
       d.first_name || ' ' || d.last_name AS doctor_name,
       i.prescription_item_id,
       med.medication_name,
       med.active_ingredient,
       i.dosage,
       i.frequency,
       i.duration_days,
       i.instructions
FROM public.receteler rx
INNER JOIN public.hastalar p            ON p.patient_id = rx.patient_id
INNER JOIN public.doktorlar d             ON d.doctor_id = rx.doctor_id
INNER JOIN public.recete_kalemleri i  ON i.prescription_id = rx.prescription_id
INNER JOIN public.ilaclar med       ON med.medication_id = i.medication_id;

-- 6. Tetkik sonuçları, tetkik adı ve hastayla birlikte.
CREATE OR REPLACE VIEW public.vw_examination_results AS
SELECT r.result_id,
       r.result_date,
       r.record_id,
       m.patient_id,
       p.first_name || ' ' || p.last_name AS patient_name,
       m.doctor_id,
       e.examination_name,
       e.examination_type,
       r.result_value,
       r.notes
FROM public.tetkik_sonuclari r
INNER JOIN public.muayene_kayitlari m ON m.record_id = r.record_id
INNER JOIN public.hastalar p        ON p.patient_id = m.patient_id
INNER JOIN public.tetkikler e    ON e.examination_id = r.examination_id;

-- 7. Takip gerektiren muayeneler ve hastanın varsa en yakın açık randevusu.
CREATE OR REPLACE VIEW public.vw_follow_up_patients AS
SELECT m.record_id,
       m.patient_id,
       p.first_name || ' ' || p.last_name AS patient_name,
       m.doctor_id,
       d.first_name || ' ' || d.last_name AS doctor_name,
       m.examination_date,
       (SELECT min(a.appointment_date + a.appointment_time)
        FROM public.randevular a
        INNER JOIN public.randevu_durumlari st ON st.status_id = a.status_id
        WHERE a.patient_id = m.patient_id
          AND st.status_name IN ('Planlandı', 'Onaylandı')
          AND a.appointment_date + a.appointment_time >= public.fn_hospital_now()) AS next_appointment
FROM public.muayene_kayitlari m
INNER JOIN public.hastalar p ON p.patient_id = m.patient_id
INNER JOIN public.doktorlar d  ON d.doctor_id = m.doctor_id
WHERE m.follow_up_required;

-- 8. Doktorların çalışma aralıkları ve kalan randevu kapasitesi.
--    Kapasite, aralığa sığan tam randevu sayısıdır (süre: fn_appointment_slot_minutes).
CREATE OR REPLACE VIEW public.vw_doctor_availability AS
SELECT t.schedule_id,
       t.doctor_id,
       t.doctor_name,
       t.department_name,
       t.work_date,
       t.start_time,
       t.end_time,
       t.is_available,
       t.capacity,
       t.booked,
       CASE WHEN t.is_available THEN greatest(t.capacity - t.booked, 0) ELSE 0 END AS free_slots
FROM (
    SELECT s.schedule_id,
           s.doctor_id,
           d.first_name || ' ' || d.last_name AS doctor_name,
           dep.department_name,
           s.work_date,
           s.start_time,
           s.end_time,
           s.is_available,
           floor(extract(epoch FROM s.end_time - s.start_time)
                 / (60 * public.fn_appointment_slot_minutes()))::integer AS capacity,
           (SELECT count(*)
            FROM public.randevular a
            INNER JOIN public.randevu_durumlari st ON st.status_id = a.status_id
            WHERE a.schedule_id = s.schedule_id
              AND st.status_name <> 'İptal Edildi')::integer AS booked
    FROM public.doktor_calisma_saatleri s
    INNER JOIN public.doktorlar d       ON d.doctor_id = s.doctor_id
    INNER JOIN public.bolumler dep ON dep.department_id = d.department_id
) t;

-- 9. İlaç kalemi başına kullanım özeti. Kaydı olmayan kalemde oran NULL kalır.
CREATE OR REPLACE VIEW public.vw_medication_usage AS
SELECT i.prescription_item_id,
       rx.patient_id,
       p.first_name || ' ' || p.last_name AS patient_name,
       med.medication_name,
       count(l.log_id) FILTER (WHERE l.status = 'Alındı')  AS taken_count,
       count(l.log_id) FILTER (WHERE l.status = 'Atlandı') AS skipped_count,
       max(l.taken_at)                                     AS last_log_at,
       round(100.0 * count(l.log_id) FILTER (WHERE l.status = 'Alındı')
             / nullif(count(l.log_id), 0), 1)              AS taken_percent
FROM public.recete_kalemleri i
INNER JOIN public.receteler rx ON rx.prescription_id = i.prescription_id
INNER JOIN public.hastalar p       ON p.patient_id = rx.patient_id
INNER JOIN public.ilaclar med  ON med.medication_id = i.medication_id
LEFT JOIN public.ilac_kullanim_kayitlari l ON l.prescription_item_id = i.prescription_item_id
GROUP BY i.prescription_item_id, rx.patient_id, p.first_name, p.last_name, med.medication_name;

COMMIT;

-- Geri alma (veri silinmez):
-- DROP VIEW public.vw_appointment_details, public.vw_doctor_workload, public.vw_department_workload,
--     public.vw_patient_medical_history, public.vw_prescription_details, public.vw_examination_results,
--     public.vw_follow_up_patients, public.vw_doctor_availability, public.vw_medication_usage;
