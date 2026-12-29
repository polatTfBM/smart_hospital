-- Smart Hospital: ek indexler (PostgreSQL 14 ve üzeri)
-- Birincil anahtar ve UNIQUE kısıtlarının indexleri kendiliğinden vardır, burada tekrarlanmaz.
-- Veritabanında önceden bulunan şu indexler de tekrarlanmaz:
--   idx_appointments_doctor_date, idx_appointments_patient, idx_doctor_schedules_doctor_date,
--   idx_exam_results_record, idx_medical_records_patient, idx_prescriptions_patient, uq_triage_pending_patient
-- PostgreSQL yabancı anahtar sütunlarına kendiliğinden index açmaz; aşağıdakilerin çoğu bu yüzden vardır.
-- Çalıştırma: psql -d smart_hospital -v ON_ERROR_STOP=1 -f indexes.sql
BEGIN;

-- Tarihe göre randevu listesi, takvim, günlük ve haftalık sayımlar
CREATE INDEX IF NOT EXISTS idx_appointments_date_time
    ON public.randevular (appointment_date, appointment_time);

-- Çalışma aralığına bağlı randevular (vw_doctor_availability; çalışma kaydı silinirken FK denetimi)
CREATE INDEX IF NOT EXISTS idx_appointments_schedule
    ON public.randevular (schedule_id);

-- Bölüme göre doktor listesi
CREATE INDEX IF NOT EXISTS idx_doctors_department
    ON public.doktorlar (department_id);

-- Doktorun muayeneleri, en yeniden eskiye
CREATE INDEX IF NOT EXISTS idx_medical_records_doctor_date
    ON public.muayene_kayitlari (doctor_id, examination_date DESC);

-- Takip gerektiren muayeneler: yalnızca ilgili satırları kapsayan kısmi index
CREATE INDEX IF NOT EXISTS idx_medical_records_follow_up
    ON public.muayene_kayitlari (examination_date)
    WHERE follow_up_required;

-- Bir tanının geçtiği muayeneler (birincil anahtar record_id ile başladığı için bu yönü karşılamaz)
CREATE INDEX IF NOT EXISTS idx_mrd_diagnosis
    ON public.muayene_tanilari (diagnosis_id);

-- Muayeneye ve doktora bağlı reçeteler
CREATE INDEX IF NOT EXISTS idx_prescriptions_record
    ON public.receteler (record_id);
CREATE INDEX IF NOT EXISTS idx_prescriptions_doctor
    ON public.receteler (doctor_id);

-- Reçetenin ilaç kalemleri ve bir ilacın geçtiği kalemler
CREATE INDEX IF NOT EXISTS idx_prescription_items_prescription
    ON public.recete_kalemleri (prescription_id);
CREATE INDEX IF NOT EXISTS idx_prescription_items_medication
    ON public.recete_kalemleri (medication_id);

-- İlaç kaleminin kullanım kayıtları, zamana göre
CREATE INDEX IF NOT EXISTS idx_med_logs_item_taken
    ON public.ilac_kullanim_kayitlari (prescription_item_id, taken_at);

COMMIT;

-- Bilerek eklenmeyenler:
--   * status_id ve priority_id: yalnızca birkaç farklı değer alır, tek başına index az satır eler.
--   * Ad araması: '%metin%' kalıbı B-tree index kullanamaz; gerekirse pg_trgm eklentisi düşünülebilir.

-- Geri alma (veri silinmez):
-- DROP INDEX public.idx_appointments_date_time, public.idx_appointments_schedule, public.idx_doctors_department,
--     public.idx_medical_records_doctor_date, public.idx_medical_records_follow_up, public.idx_mrd_diagnosis,
--     public.idx_prescriptions_record, public.idx_prescriptions_doctor,
--     public.idx_prescription_items_prescription, public.idx_prescription_items_medication,
--     public.idx_med_logs_item_taken;
