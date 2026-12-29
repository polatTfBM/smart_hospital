-- Smart Hospital: birincil anahtar, benzersizlik ve yabancı anahtar kısıtları ile ilk indexler
-- Çalışan veritabanının sistem kataloğundan (pg_dump --schema-only) üretilmiştir.
-- UYARI: Yalnızca BOŞ bir veritabanına kurulum içindir; var olan smart_hospital veritabanında çalıştırmayın.
-- Önce schema.sql çalıştırılmalıdır.
BEGIN;

-- Birincil anahtarlar
ALTER TABLE public.randevu_oncelikleri
    ADD CONSTRAINT appointment_priorities_pkey PRIMARY KEY (priority_id);
ALTER TABLE public.randevu_durumlari
    ADD CONSTRAINT appointment_statuses_pkey PRIMARY KEY (status_id);
ALTER TABLE public.randevular
    ADD CONSTRAINT appointments_pkey PRIMARY KEY (appointment_id);
ALTER TABLE public.bolumler
    ADD CONSTRAINT departments_pkey PRIMARY KEY (department_id);
ALTER TABLE public.tanilar
    ADD CONSTRAINT diagnoses_pkey PRIMARY KEY (diagnosis_id);
ALTER TABLE public.doktor_calisma_saatleri
    ADD CONSTRAINT doctor_schedules_pkey PRIMARY KEY (schedule_id);
ALTER TABLE public.doktorlar
    ADD CONSTRAINT doctors_pkey PRIMARY KEY (doctor_id);
ALTER TABLE public.tetkik_sonuclari
    ADD CONSTRAINT examination_results_pkey PRIMARY KEY (result_id);
ALTER TABLE public.tetkikler
    ADD CONSTRAINT examinations_pkey PRIMARY KEY (examination_id);
ALTER TABLE public.muayene_tanilari
    ADD CONSTRAINT medical_record_diagnoses_pkey PRIMARY KEY (record_id, diagnosis_id);
ALTER TABLE public.muayene_kayitlari
    ADD CONSTRAINT medical_records_pkey PRIMARY KEY (record_id);
ALTER TABLE public.ilac_kullanim_kayitlari
    ADD CONSTRAINT medication_administration_logs_pkey PRIMARY KEY (log_id);
ALTER TABLE public.ilaclar
    ADD CONSTRAINT medications_pkey PRIMARY KEY (medication_id);
ALTER TABLE public.hasta_etkinlestirme_kodlari
    ADD CONSTRAINT patient_activation_codes_pkey PRIMARY KEY (code_id);
ALTER TABLE public.hastalar
    ADD CONSTRAINT patients_pkey PRIMARY KEY (patient_id);
ALTER TABLE public.recete_kalemleri
    ADD CONSTRAINT prescription_items_pkey PRIMARY KEY (prescription_item_id);
ALTER TABLE public.receteler
    ADD CONSTRAINT prescriptions_pkey PRIMARY KEY (prescription_id);
ALTER TABLE public.roller
    ADD CONSTRAINT roles_pkey PRIMARY KEY (role_id);
ALTER TABLE public.sikayet_basvurulari
    ADD CONSTRAINT triage_requests_pkey PRIMARY KEY (request_id);
ALTER TABLE public.kullanici_rolleri
    ADD CONSTRAINT user_roles_pkey PRIMARY KEY (user_id, role_id);
ALTER TABLE public.kullanicilar
    ADD CONSTRAINT users_pkey PRIMARY KEY (user_id);

-- Benzersizlik kısıtları
ALTER TABLE public.randevu_oncelikleri
    ADD CONSTRAINT appointment_priorities_priority_level_key UNIQUE (priority_level);
ALTER TABLE public.randevu_oncelikleri
    ADD CONSTRAINT appointment_priorities_priority_name_key UNIQUE (priority_name);
ALTER TABLE public.randevu_durumlari
    ADD CONSTRAINT appointment_statuses_status_name_key UNIQUE (status_name);
ALTER TABLE public.bolumler
    ADD CONSTRAINT departments_department_name_key UNIQUE (department_name);
ALTER TABLE public.tanilar
    ADD CONSTRAINT diagnoses_diagnosis_code_key UNIQUE (diagnosis_code);
ALTER TABLE public.doktorlar
    ADD CONSTRAINT doctors_user_id_key UNIQUE (user_id);
ALTER TABLE public.tetkikler
    ADD CONSTRAINT examinations_examination_name_key UNIQUE (examination_name);
ALTER TABLE public.muayene_kayitlari
    ADD CONSTRAINT medical_records_appointment_id_key UNIQUE (appointment_id);
ALTER TABLE public.ilaclar
    ADD CONSTRAINT medications_medication_name_key UNIQUE (medication_name);
ALTER TABLE public.hastalar
    ADD CONSTRAINT patients_email_key UNIQUE (email);
ALTER TABLE public.hastalar
    ADD CONSTRAINT patients_national_id_key UNIQUE (national_id);
ALTER TABLE public.roller
    ADD CONSTRAINT roles_role_name_key UNIQUE (role_name);
ALTER TABLE public.hasta_etkinlestirme_kodlari
    ADD CONSTRAINT uq_activation_patient UNIQUE (patient_id);
ALTER TABLE public.doktor_calisma_saatleri
    ADD CONSTRAINT uq_doctor_schedule_slot UNIQUE (doctor_id, work_date, start_time);
ALTER TABLE public.hastalar
    ADD CONSTRAINT uq_patients_user_id UNIQUE (user_id);
ALTER TABLE public.kullanicilar
    ADD CONSTRAINT users_email_key UNIQUE (email);
ALTER TABLE public.kullanicilar
    ADD CONSTRAINT users_username_key UNIQUE (username);

-- Yabancı anahtarlar
ALTER TABLE public.hasta_etkinlestirme_kodlari
    ADD CONSTRAINT fk_activation_created_by FOREIGN KEY (created_by) REFERENCES public.kullanicilar(user_id) ON DELETE SET NULL;
ALTER TABLE public.hasta_etkinlestirme_kodlari
    ADD CONSTRAINT fk_activation_patient FOREIGN KEY (patient_id) REFERENCES public.hastalar(patient_id) ON DELETE CASCADE;
ALTER TABLE public.randevular
    ADD CONSTRAINT fk_appointments_doctor FOREIGN KEY (doctor_id) REFERENCES public.doktorlar(doctor_id) ON DELETE RESTRICT;
ALTER TABLE public.randevular
    ADD CONSTRAINT fk_appointments_patient FOREIGN KEY (patient_id) REFERENCES public.hastalar(patient_id) ON DELETE RESTRICT;
ALTER TABLE public.randevular
    ADD CONSTRAINT fk_appointments_priority FOREIGN KEY (priority_id) REFERENCES public.randevu_oncelikleri(priority_id) ON DELETE RESTRICT;
ALTER TABLE public.randevular
    ADD CONSTRAINT fk_appointments_schedule FOREIGN KEY (schedule_id) REFERENCES public.doktor_calisma_saatleri(schedule_id) ON DELETE SET NULL;
ALTER TABLE public.randevular
    ADD CONSTRAINT fk_appointments_status FOREIGN KEY (status_id) REFERENCES public.randevu_durumlari(status_id) ON DELETE RESTRICT;
ALTER TABLE public.doktorlar
    ADD CONSTRAINT fk_doctors_department FOREIGN KEY (department_id) REFERENCES public.bolumler(department_id) ON DELETE RESTRICT;
ALTER TABLE public.doktorlar
    ADD CONSTRAINT fk_doctors_user FOREIGN KEY (user_id) REFERENCES public.kullanicilar(user_id) ON DELETE RESTRICT;
ALTER TABLE public.tetkik_sonuclari
    ADD CONSTRAINT fk_exam_results_examination FOREIGN KEY (examination_id) REFERENCES public.tetkikler(examination_id) ON DELETE RESTRICT;
ALTER TABLE public.tetkik_sonuclari
    ADD CONSTRAINT fk_exam_results_record FOREIGN KEY (record_id) REFERENCES public.muayene_kayitlari(record_id) ON DELETE CASCADE;
ALTER TABLE public.ilac_kullanim_kayitlari
    ADD CONSTRAINT fk_med_logs_item FOREIGN KEY (prescription_item_id) REFERENCES public.recete_kalemleri(prescription_item_id) ON DELETE CASCADE;
ALTER TABLE public.muayene_kayitlari
    ADD CONSTRAINT fk_medical_records_appointment FOREIGN KEY (appointment_id) REFERENCES public.randevular(appointment_id) ON DELETE SET NULL;
ALTER TABLE public.muayene_kayitlari
    ADD CONSTRAINT fk_medical_records_doctor FOREIGN KEY (doctor_id) REFERENCES public.doktorlar(doctor_id) ON DELETE RESTRICT;
ALTER TABLE public.muayene_kayitlari
    ADD CONSTRAINT fk_medical_records_patient FOREIGN KEY (patient_id) REFERENCES public.hastalar(patient_id) ON DELETE RESTRICT;
ALTER TABLE public.muayene_tanilari
    ADD CONSTRAINT fk_mrd_diagnosis FOREIGN KEY (diagnosis_id) REFERENCES public.tanilar(diagnosis_id) ON DELETE RESTRICT;
ALTER TABLE public.muayene_tanilari
    ADD CONSTRAINT fk_mrd_record FOREIGN KEY (record_id) REFERENCES public.muayene_kayitlari(record_id) ON DELETE CASCADE;
ALTER TABLE public.hastalar
    ADD CONSTRAINT fk_patients_user FOREIGN KEY (user_id) REFERENCES public.kullanicilar(user_id) ON DELETE SET NULL;
ALTER TABLE public.recete_kalemleri
    ADD CONSTRAINT fk_pi_medication FOREIGN KEY (medication_id) REFERENCES public.ilaclar(medication_id) ON DELETE RESTRICT;
ALTER TABLE public.recete_kalemleri
    ADD CONSTRAINT fk_pi_prescription FOREIGN KEY (prescription_id) REFERENCES public.receteler(prescription_id) ON DELETE CASCADE;
ALTER TABLE public.receteler
    ADD CONSTRAINT fk_prescriptions_doctor FOREIGN KEY (doctor_id) REFERENCES public.doktorlar(doctor_id) ON DELETE RESTRICT;
ALTER TABLE public.receteler
    ADD CONSTRAINT fk_prescriptions_patient FOREIGN KEY (patient_id) REFERENCES public.hastalar(patient_id) ON DELETE RESTRICT;
ALTER TABLE public.receteler
    ADD CONSTRAINT fk_prescriptions_record FOREIGN KEY (record_id) REFERENCES public.muayene_kayitlari(record_id) ON DELETE RESTRICT;
ALTER TABLE public.doktor_calisma_saatleri
    ADD CONSTRAINT fk_schedules_doctor FOREIGN KEY (doctor_id) REFERENCES public.doktorlar(doctor_id) ON DELETE CASCADE;
ALTER TABLE public.sikayet_basvurulari
    ADD CONSTRAINT fk_triage_appointment FOREIGN KEY (appointment_id) REFERENCES public.randevular(appointment_id) ON DELETE SET NULL;
ALTER TABLE public.sikayet_basvurulari
    ADD CONSTRAINT fk_triage_department FOREIGN KEY (suggested_department_id) REFERENCES public.bolumler(department_id) ON DELETE SET NULL;
ALTER TABLE public.sikayet_basvurulari
    ADD CONSTRAINT fk_triage_patient FOREIGN KEY (patient_id) REFERENCES public.hastalar(patient_id) ON DELETE CASCADE;
ALTER TABLE public.sikayet_basvurulari
    ADD CONSTRAINT fk_triage_resolved_by FOREIGN KEY (resolved_by) REFERENCES public.kullanicilar(user_id) ON DELETE SET NULL;
ALTER TABLE public.kullanici_rolleri
    ADD CONSTRAINT fk_user_roles_role FOREIGN KEY (role_id) REFERENCES public.roller(role_id) ON DELETE RESTRICT;
ALTER TABLE public.kullanici_rolleri
    ADD CONSTRAINT fk_user_roles_user FOREIGN KEY (user_id) REFERENCES public.kullanicilar(user_id) ON DELETE CASCADE;

-- Başlangıçta var olan indexler (sonradan eklenenler indexes.sql dosyasındadır)
CREATE INDEX idx_appointments_doctor_date ON public.randevular USING btree (doctor_id, appointment_date);
CREATE INDEX idx_appointments_patient ON public.randevular USING btree (patient_id);
CREATE INDEX idx_doctor_schedules_doctor_date ON public.doktor_calisma_saatleri USING btree (doctor_id, work_date);
CREATE INDEX idx_exam_results_record ON public.tetkik_sonuclari USING btree (record_id);
CREATE INDEX idx_medical_records_patient ON public.muayene_kayitlari USING btree (patient_id);
CREATE INDEX idx_prescriptions_patient ON public.receteler USING btree (patient_id);
CREATE UNIQUE INDEX uq_triage_pending_patient ON public.sikayet_basvurulari USING btree (patient_id) WHERE ((status)::text = 'Bekliyor'::text);

COMMIT;
