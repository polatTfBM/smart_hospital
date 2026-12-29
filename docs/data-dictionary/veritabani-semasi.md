# Veritabanı Şeması ve Veri Sözlüğü

- **Veritabanı:** `smart_hospital`, PostgreSQL 17.11, `public` şeması
- **Kaynak:** 27.12.2026 tarihinde salt okunur oturumla alınan sistem kataloğu çıktısı. Doküman bu çıktıdan yazıldı; sonraki veritabanı değişikliklerini içermez.
- **Güncelleme tarihi:** 29.12.2026 (tablo adları `V006` geçişiyle Türkçeye çevrildi; sütun, kısıt, index ve sequence adları aynı kaldı)

## 1. Özet

| Nesne | Sayı |
|---|---|
| Tablo | 21 (başlangıçtaki 19 tablo ve sonradan eklenen `sikayet_basvurulari`, `hasta_etkinlestirme_kodlari`) |
| Sütun | 123 |
| Birincil anahtar | 21 (2 tanesi bileşik) |
| Yabancı anahtar | 30 |
| Benzersizlik kısıtı (UNIQUE) | 17 |
| Kontrol kısıtı (CHECK) | 13 |
| Index | 56 (21 birincil anahtar, 17 UNIQUE, 18 ek index) |
| Sequence | 19 (identity sütunlarına ait) |
| Trigger | 5 |
| Stored procedure | 5 |
| Fonksiyon | 8 (5 trigger fonksiyonu, 3 yardımcı) |
| View | 9 (materialized view yok) |
| Enum ve domain türü | Yok |

## 2. Tablolar

- **Identity:** değer `GENERATED ALWAYS AS IDENTITY` ile veritabanı tarafından üretilir.
- **Identity (BY DEFAULT):** değer verilmezse veritabanı üretir; elle değer verilmesine de izin vardır.
- **PK:** birincil anahtar, **FK:** yabancı anahtar, **UQ:** tek başına benzersiz sütun.

**Başlangıçtaki 19 tablo:** 2.1 – 2.19

### 2.1. `randevu_oncelikleri`

Randevu öncelik tanımları.

| Sütun | Tür | Boş olabilir | Varsayılan | Anahtar |
|---|---|---|---|---|
| `priority_id` | `bigint` | Hayır | Identity | PK |
| `priority_name` | `character varying(30)` | Hayır | – | UQ |
| `priority_level` | `smallint` | Hayır | – | UQ |
| `description` | `text` | Evet | – | – |

### 2.2. `randevu_durumlari`

Randevu durum tanımları.

| Sütun | Tür | Boş olabilir | Varsayılan | Anahtar |
|---|---|---|---|---|
| `status_id` | `bigint` | Hayır | Identity | PK |
| `status_name` | `character varying(30)` | Hayır | – | UQ |

### 2.3. `randevular`

Randevular.

| Sütun | Tür | Boş olabilir | Varsayılan | Anahtar |
|---|---|---|---|---|
| `appointment_id` | `bigint` | Hayır | Identity | PK |
| `patient_id` | `bigint` | Hayır | – | FK → `hastalar` |
| `doctor_id` | `bigint` | Hayır | – | FK → `doktorlar` |
| `schedule_id` | `bigint` | Evet | – | FK → `doktor_calisma_saatleri` |
| `priority_id` | `bigint` | Hayır | – | FK → `randevu_oncelikleri` |
| `status_id` | `bigint` | Hayır | – | FK → `randevu_durumlari` |
| `appointment_date` | `date` | Hayır | – | – |
| `appointment_time` | `time without time zone` | Hayır | – | – |
| `reason` | `text` | Evet | – | – |
| `created_at` | `timestamp without time zone` | Hayır | `CURRENT_TIMESTAMP` | – |

### 2.4. `bolumler`

Hastane bölümleri.

| Sütun | Tür | Boş olabilir | Varsayılan | Anahtar |
|---|---|---|---|---|
| `department_id` | `bigint` | Hayır | Identity | PK |
| `department_name` | `character varying(100)` | Hayır | – | UQ |
| `description` | `text` | Evet | – | – |

### 2.5. `tanilar`

Tanı kataloğu.

| Sütun | Tür | Boş olabilir | Varsayılan | Anahtar |
|---|---|---|---|---|
| `diagnosis_id` | `bigint` | Hayır | Identity | PK |
| `diagnosis_code` | `character varying(30)` | Hayır | – | UQ |
| `diagnosis_name` | `character varying(150)` | Hayır | – | – |
| `description` | `text` | Evet | – | – |

### 2.6. `doktor_calisma_saatleri`

Doktorların çalışma aralıkları.

| Sütun | Tür | Boş olabilir | Varsayılan | Anahtar |
|---|---|---|---|---|
| `schedule_id` | `bigint` | Hayır | Identity | PK |
| `doctor_id` | `bigint` | Hayır | – | FK → `doktorlar` |
| `work_date` | `date` | Hayır | – | – |
| `start_time` | `time without time zone` | Hayır | – | – |
| `end_time` | `time without time zone` | Hayır | – | – |
| `is_available` | `boolean` | Hayır | `true` | – |

### 2.7. `doktorlar`

Doktorlar.

| Sütun | Tür | Boş olabilir | Varsayılan | Anahtar |
|---|---|---|---|---|
| `doctor_id` | `bigint` | Hayır | Identity | PK |
| `department_id` | `bigint` | Hayır | – | FK → `bolumler` |
| `user_id` | `bigint` | Hayır | – | FK → `kullanicilar`, UQ |
| `first_name` | `character varying(50)` | Hayır | – | – |
| `last_name` | `character varying(50)` | Hayır | – | – |
| `specialization` | `character varying(100)` | Hayır | – | – |
| `phone` | `character varying(20)` | Evet | – | – |

### 2.8. `tetkik_sonuclari`

Tetkik sonuçları.

| Sütun | Tür | Boş olabilir | Varsayılan | Anahtar |
|---|---|---|---|---|
| `result_id` | `bigint` | Hayır | Identity | PK |
| `examination_id` | `bigint` | Hayır | – | FK → `tetkikler` |
| `record_id` | `bigint` | Hayır | – | FK → `muayene_kayitlari` |
| `result_value` | `text` | Hayır | – | – |
| `result_date` | `timestamp without time zone` | Hayır | `CURRENT_TIMESTAMP` | – |
| `notes` | `text` | Evet | – | – |

### 2.9. `tetkikler`

Tetkik kataloğu.

| Sütun | Tür | Boş olabilir | Varsayılan | Anahtar |
|---|---|---|---|---|
| `examination_id` | `bigint` | Hayır | Identity | PK |
| `examination_name` | `character varying(120)` | Hayır | – | UQ |
| `examination_type` | `character varying(50)` | Hayır | – | – |
| `description` | `text` | Evet | – | – |

### 2.10. `muayene_tanilari`

Muayene ile tanı arasındaki çoka-çok ilişki.

| Sütun | Tür | Boş olabilir | Varsayılan | Anahtar |
|---|---|---|---|---|
| `record_id` | `bigint` | Hayır | – | PK, FK → `muayene_kayitlari` |
| `diagnosis_id` | `bigint` | Hayır | – | PK, FK → `tanilar` |
| `notes` | `text` | Evet | – | – |

### 2.11. `muayene_kayitlari`

Muayene kayıtları.

| Sütun | Tür | Boş olabilir | Varsayılan | Anahtar |
|---|---|---|---|---|
| `record_id` | `bigint` | Hayır | Identity | PK |
| `patient_id` | `bigint` | Hayır | – | FK → `hastalar` |
| `doctor_id` | `bigint` | Hayır | – | FK → `doktorlar` |
| `appointment_id` | `bigint` | Evet | – | FK → `randevular`, UQ |
| `examination_date` | `timestamp without time zone` | Hayır | `CURRENT_TIMESTAMP` | – |
| `symptoms` | `text` | Evet | – | – |
| `examination_notes` | `text` | Evet | – | – |
| `follow_up_required` | `boolean` | Hayır | `false` | – |

### 2.12. `ilac_kullanim_kayitlari`

İlaç kullanım kayıtları.

| Sütun | Tür | Boş olabilir | Varsayılan | Anahtar |
|---|---|---|---|---|
| `log_id` | `bigint` | Hayır | Identity | PK |
| `prescription_item_id` | `bigint` | Hayır | – | FK → `recete_kalemleri` |
| `taken_at` | `timestamp without time zone` | Hayır | `CURRENT_TIMESTAMP` | – |
| `status` | `character varying(20)` | Hayır | – | – |
| `notes` | `text` | Evet | – | – |

### 2.13. `ilaclar`

İlaç kataloğu.

| Sütun | Tür | Boş olabilir | Varsayılan | Anahtar |
|---|---|---|---|---|
| `medication_id` | `bigint` | Hayır | Identity | PK |
| `medication_name` | `character varying(150)` | Hayır | – | UQ |
| `active_ingredient` | `character varying(150)` | Hayır | – | – |
| `dosage_form` | `character varying(50)` | Hayır | – | – |
| `description` | `text` | Evet | – | – |

### 2.14. `hastalar`

Hastalar.

| Sütun | Tür | Boş olabilir | Varsayılan | Anahtar |
|---|---|---|---|---|
| `patient_id` | `bigint` | Hayır | Identity | PK |
| `national_id` | `character varying(11)` | Hayır | – | UQ |
| `first_name` | `character varying(50)` | Hayır | – | – |
| `last_name` | `character varying(50)` | Hayır | – | – |
| `birth_date` | `date` | Hayır | – | – |
| `gender` | `character varying(15)` | Hayır | – | – |
| `phone` | `character varying(20)` | Hayır | – | – |
| `email` | `character varying(120)` | Evet | – | UQ |
| `address` | `text` | Evet | – | – |
| `created_at` | `timestamp without time zone` | Hayır | `CURRENT_TIMESTAMP` | – |
| `user_id` | `bigint` | Evet | – | FK → `kullanicilar`, UQ |

### 2.15. `recete_kalemleri`

Reçetedeki ilaç kalemleri.

| Sütun | Tür | Boş olabilir | Varsayılan | Anahtar |
|---|---|---|---|---|
| `prescription_item_id` | `bigint` | Hayır | Identity | PK |
| `prescription_id` | `bigint` | Hayır | – | FK → `receteler` |
| `medication_id` | `bigint` | Hayır | – | FK → `ilaclar` |
| `dosage` | `character varying(50)` | Hayır | – | – |
| `frequency` | `character varying(50)` | Hayır | – | – |
| `duration_days` | `smallint` | Hayır | – | – |
| `instructions` | `text` | Evet | – | – |

### 2.16. `receteler`

Reçeteler.

| Sütun | Tür | Boş olabilir | Varsayılan | Anahtar |
|---|---|---|---|---|
| `prescription_id` | `bigint` | Hayır | Identity | PK |
| `record_id` | `bigint` | Hayır | – | FK → `muayene_kayitlari` |
| `patient_id` | `bigint` | Hayır | – | FK → `hastalar` |
| `doctor_id` | `bigint` | Hayır | – | FK → `doktorlar` |
| `prescription_date` | `timestamp without time zone` | Hayır | `CURRENT_TIMESTAMP` | – |
| `notes` | `text` | Evet | – | – |

### 2.17. `roller`

Kullanıcı rolleri.

| Sütun | Tür | Boş olabilir | Varsayılan | Anahtar |
|---|---|---|---|---|
| `role_id` | `bigint` | Hayır | Identity | PK |
| `role_name` | `character varying(30)` | Hayır | – | UQ |

### 2.18. `kullanici_rolleri`

Kullanıcı ile rol arasındaki çoka-çok ilişki.

| Sütun | Tür | Boş olabilir | Varsayılan | Anahtar |
|---|---|---|---|---|
| `user_id` | `bigint` | Hayır | – | PK, FK → `kullanicilar` |
| `role_id` | `bigint` | Hayır | – | PK, FK → `roller` |

### 2.19. `kullanicilar`

Kullanıcı hesapları.

| Sütun | Tür | Boş olabilir | Varsayılan | Anahtar |
|---|---|---|---|---|
| `user_id` | `bigint` | Hayır | Identity | PK |
| `username` | `character varying(50)` | Hayır | – | UQ |
| `password_hash` | `text` | Hayır | – | – |
| `email` | `character varying(120)` | Hayır | – | UQ |
| `is_active` | `boolean` | Hayır | `true` | – |
| `created_at` | `timestamp without time zone` | Hayır | `CURRENT_TIMESTAMP` | – |

**Sonradan eklenen tablolar:** 2.20 ve 2.21. İsterlerdeki 19 tablodan değildir; `database/migrations/V004__create_triage_requests.sql` ve `V005__create_patient_activation_codes.sql` ile oluşturulmuştur.

### 2.20. `sikayet_basvurulari`

Hastanın yazdığı ve kendiliğinden yönlendirilemeyen şikâyet başvuruları.

| Sütun | Tür | Boş olabilir | Varsayılan | Anahtar |
|---|---|---|---|---|
| `request_id` | `bigint` | Hayır | Identity (BY DEFAULT) | PK |
| `patient_id` | `bigint` | Hayır | – | FK → `hastalar` |
| `suggested_department_id` | `bigint` | Evet | – | FK → `bolumler` |
| `appointment_id` | `bigint` | Evet | – | FK → `randevular` |
| `resolved_by` | `bigint` | Evet | – | FK → `kullanicilar` |
| `complaint` | `text` | Hayır | – | – |
| `severity` | `character varying(10)` | Hayır | – | – |
| `duration_days` | `integer` | Hayır | – | – |
| `urgency` | `character varying(10)` | Hayır | – | – |
| `evaluation` | `text` | Hayır | – | – |
| `status` | `character varying(15)` | Hayır | `'Bekliyor'::character varying` | – |
| `resolution_note` | `text` | Evet | – | – |
| `created_at` | `timestamp without time zone` | Hayır | `CURRENT_TIMESTAMP` | – |
| `resolved_at` | `timestamp without time zone` | Evet | – | – |

### 2.21. `hasta_etkinlestirme_kodlari`

Personelin eklediği hastanın kendi hesabını açması için verilen tek kullanımlık kodlar. Hasta başına tek satır vardır; kodun kendisi değil BCrypt özeti saklanır.

| Sütun | Tür | Boş olabilir | Varsayılan | Anahtar |
|---|---|---|---|---|
| `code_id` | `bigint` | Hayır | Identity | PK |
| `patient_id` | `bigint` | Hayır | – | FK → `hastalar`, UQ |
| `code_hash` | `text` | Hayır | – | – |
| `created_by` | `bigint` | Evet | – | FK → `kullanicilar` |
| `created_at` | `timestamp without time zone` | Hayır | `CURRENT_TIMESTAMP` | – |
| `expires_at` | `timestamp without time zone` | Hayır | – | – |
| `used_at` | `timestamp without time zone` | Evet | – | – |
| `failed_attempts` | `integer` | Hayır | `0` | – |

## 3. Birincil anahtarlar

| Kısıt | Tablo | Sütun |
|---|---|---|
| `appointment_priorities_pkey` | `randevu_oncelikleri` | `priority_id` |
| `appointment_statuses_pkey` | `randevu_durumlari` | `status_id` |
| `appointments_pkey` | `randevular` | `appointment_id` |
| `departments_pkey` | `bolumler` | `department_id` |
| `diagnoses_pkey` | `tanilar` | `diagnosis_id` |
| `doctor_schedules_pkey` | `doktor_calisma_saatleri` | `schedule_id` |
| `doctors_pkey` | `doktorlar` | `doctor_id` |
| `examination_results_pkey` | `tetkik_sonuclari` | `result_id` |
| `examinations_pkey` | `tetkikler` | `examination_id` |
| `medical_record_diagnoses_pkey` | `muayene_tanilari` | `record_id`, `diagnosis_id` |
| `medical_records_pkey` | `muayene_kayitlari` | `record_id` |
| `medication_administration_logs_pkey` | `ilac_kullanim_kayitlari` | `log_id` |
| `medications_pkey` | `ilaclar` | `medication_id` |
| `patients_pkey` | `hastalar` | `patient_id` |
| `prescription_items_pkey` | `recete_kalemleri` | `prescription_item_id` |
| `prescriptions_pkey` | `receteler` | `prescription_id` |
| `roles_pkey` | `roller` | `role_id` |
| `user_roles_pkey` | `kullanici_rolleri` | `user_id`, `role_id` |
| `users_pkey` | `kullanicilar` | `user_id` |
| `triage_requests_pkey` | `sikayet_basvurulari` | `request_id` |
| `patient_activation_codes_pkey` | `hasta_etkinlestirme_kodlari` | `code_id` |

## 4. Yabancı anahtarlar

Tanımların hiçbirinde `ON UPDATE` kuralı yazılı değildir; PostgreSQL bu durumda varsayılan `NO ACTION` kuralını uygular. Her yabancı anahtar, hedef tablonun birincil anahtarını gösterir.

| Kısıt | Kaynak | Hedef | Silme kuralı | Güncelleme kuralı |
|---|---|---|---|---|
| `fk_appointments_doctor` | `randevular.doctor_id` | `doktorlar.doctor_id` | `RESTRICT` | `NO ACTION` |
| `fk_appointments_patient` | `randevular.patient_id` | `hastalar.patient_id` | `RESTRICT` | `NO ACTION` |
| `fk_appointments_priority` | `randevular.priority_id` | `randevu_oncelikleri.priority_id` | `RESTRICT` | `NO ACTION` |
| `fk_appointments_schedule` | `randevular.schedule_id` | `doktor_calisma_saatleri.schedule_id` | `SET NULL` | `NO ACTION` |
| `fk_appointments_status` | `randevular.status_id` | `randevu_durumlari.status_id` | `RESTRICT` | `NO ACTION` |
| `fk_schedules_doctor` | `doktor_calisma_saatleri.doctor_id` | `doktorlar.doctor_id` | `CASCADE` | `NO ACTION` |
| `fk_doctors_department` | `doktorlar.department_id` | `bolumler.department_id` | `RESTRICT` | `NO ACTION` |
| `fk_doctors_user` | `doktorlar.user_id` | `kullanicilar.user_id` | `RESTRICT` | `NO ACTION` |
| `fk_exam_results_examination` | `tetkik_sonuclari.examination_id` | `tetkikler.examination_id` | `RESTRICT` | `NO ACTION` |
| `fk_exam_results_record` | `tetkik_sonuclari.record_id` | `muayene_kayitlari.record_id` | `CASCADE` | `NO ACTION` |
| `fk_mrd_diagnosis` | `muayene_tanilari.diagnosis_id` | `tanilar.diagnosis_id` | `RESTRICT` | `NO ACTION` |
| `fk_mrd_record` | `muayene_tanilari.record_id` | `muayene_kayitlari.record_id` | `CASCADE` | `NO ACTION` |
| `fk_medical_records_appointment` | `muayene_kayitlari.appointment_id` | `randevular.appointment_id` | `SET NULL` | `NO ACTION` |
| `fk_medical_records_doctor` | `muayene_kayitlari.doctor_id` | `doktorlar.doctor_id` | `RESTRICT` | `NO ACTION` |
| `fk_medical_records_patient` | `muayene_kayitlari.patient_id` | `hastalar.patient_id` | `RESTRICT` | `NO ACTION` |
| `fk_patients_user` | `hastalar.user_id` | `kullanicilar.user_id` | `SET NULL` | `NO ACTION` |
| `fk_med_logs_item` | `ilac_kullanim_kayitlari.prescription_item_id` | `recete_kalemleri.prescription_item_id` | `CASCADE` | `NO ACTION` |
| `fk_pi_medication` | `recete_kalemleri.medication_id` | `ilaclar.medication_id` | `RESTRICT` | `NO ACTION` |
| `fk_pi_prescription` | `recete_kalemleri.prescription_id` | `receteler.prescription_id` | `CASCADE` | `NO ACTION` |
| `fk_prescriptions_doctor` | `receteler.doctor_id` | `doktorlar.doctor_id` | `RESTRICT` | `NO ACTION` |
| `fk_prescriptions_patient` | `receteler.patient_id` | `hastalar.patient_id` | `RESTRICT` | `NO ACTION` |
| `fk_prescriptions_record` | `receteler.record_id` | `muayene_kayitlari.record_id` | `RESTRICT` | `NO ACTION` |
| `fk_activation_created_by` | `hasta_etkinlestirme_kodlari.created_by` | `kullanicilar.user_id` | `SET NULL` | `NO ACTION` |
| `fk_activation_patient` | `hasta_etkinlestirme_kodlari.patient_id` | `hastalar.patient_id` | `CASCADE` | `NO ACTION` |
| `fk_triage_appointment` | `sikayet_basvurulari.appointment_id` | `randevular.appointment_id` | `SET NULL` | `NO ACTION` |
| `fk_triage_department` | `sikayet_basvurulari.suggested_department_id` | `bolumler.department_id` | `SET NULL` | `NO ACTION` |
| `fk_triage_patient` | `sikayet_basvurulari.patient_id` | `hastalar.patient_id` | `CASCADE` | `NO ACTION` |
| `fk_triage_resolved_by` | `sikayet_basvurulari.resolved_by` | `kullanicilar.user_id` | `SET NULL` | `NO ACTION` |
| `fk_user_roles_role` | `kullanici_rolleri.role_id` | `roller.role_id` | `RESTRICT` | `NO ACTION` |
| `fk_user_roles_user` | `kullanici_rolleri.user_id` | `kullanicilar.user_id` | `CASCADE` | `NO ACTION` |

- `RESTRICT`: bağlı kayıt varken ana kayıt silinemez.
- `CASCADE`: ana kayıt silinince bağlı kayıtlar da silinir.
- `SET NULL`: ana kayıt silinince bağlantı sütunu boşaltılır.

`doktorlar.user_id`, `hastalar.user_id`, `muayene_kayitlari.appointment_id` ve `hasta_etkinlestirme_kodlari.patient_id` ayrıca benzersizdir; bu dört ilişki bire-birdir. `hastalar.user_id` ve `muayene_kayitlari.appointment_id` boş olabilir.

## 5. Benzersizlik kısıtları

| Kısıt | Tablo | Sütun |
|---|---|---|
| `appointment_priorities_priority_level_key` | `randevu_oncelikleri` | `priority_level` |
| `appointment_priorities_priority_name_key` | `randevu_oncelikleri` | `priority_name` |
| `appointment_statuses_status_name_key` | `randevu_durumlari` | `status_name` |
| `departments_department_name_key` | `bolumler` | `department_name` |
| `diagnoses_diagnosis_code_key` | `tanilar` | `diagnosis_code` |
| `doctors_user_id_key` | `doktorlar` | `user_id` |
| `examinations_examination_name_key` | `tetkikler` | `examination_name` |
| `medical_records_appointment_id_key` | `muayene_kayitlari` | `appointment_id` |
| `medications_medication_name_key` | `ilaclar` | `medication_name` |
| `patients_email_key` | `hastalar` | `email` |
| `patients_national_id_key` | `hastalar` | `national_id` |
| `roles_role_name_key` | `roller` | `role_name` |
| `users_email_key` | `kullanicilar` | `email` |
| `users_username_key` | `kullanicilar` | `username` |
| `uq_patients_user_id` | `hastalar` | `user_id` |
| `uq_activation_patient` | `hasta_etkinlestirme_kodlari` | `patient_id` |
| `uq_doctor_schedule_slot` | `doktor_calisma_saatleri` | `doctor_id`, `work_date`, `start_time` |

## 6. Kontrol kısıtları

| Kısıt | Tablo | Kural |
|---|---|---|
| `chk_priority_level` | `randevu_oncelikleri` | priority_level 1 ile 5 arasında olmalı |
| `chk_schedules_time` | `doktor_calisma_saatleri` | end_time, start_time değerinden sonra olmalı |
| `chk_med_logs_status` | `ilac_kullanim_kayitlari` | status yalnızca `Alındı` veya `Atlandı` olabilir |
| `chk_patients_birth_date` | `hastalar` | birth_date bugünden ileri olamaz |
| `chk_patients_gender` | `hastalar` | gender yalnızca `Erkek`, `Kadın` veya `Diğer` olabilir |
| `chk_patients_national_id` | `hastalar` | national_id tam 11 rakam olmalı |
| `chk_pi_duration` | `recete_kalemleri` | duration_days 0'dan büyük olmalı |
| `chk_activation_attempts` | `hasta_etkinlestirme_kodlari` | failed_attempts 0 ile 5 arasında olmalı |
| `chk_triage_duration` | `sikayet_basvurulari` | duration_days negatif olamaz |
| `chk_triage_resolved` | `sikayet_basvurulari` | status `Bekliyor` ise resolved_at boş, değilse dolu olmalı |
| `chk_triage_severity` | `sikayet_basvurulari` | severity yalnızca `Hafif`, `Orta` veya `Şiddetli` olabilir |
| `chk_triage_status` | `sikayet_basvurulari` | status yalnızca `Bekliyor`, `Yönlendirildi` veya `Kapatıldı` olabilir |
| `chk_triage_urgency` | `sikayet_basvurulari` | urgency yalnızca `Acil`, `Ciddi` veya `Belirsiz` olabilir |

## 7. Indexler

Her birincil anahtar ve UNIQUE kısıtı için aynı adla bir benzersiz B-tree index vardır (38 adet; 3. ve 5. bölümler). Bunların dışındaki B-tree indexler:

| Index | Tablo | Sütun |
|---|---|---|
| `idx_appointments_doctor_date` | `randevular` | `doctor_id`, `appointment_date` |
| `idx_appointments_patient` | `randevular` | `patient_id` |
| `idx_doctor_schedules_doctor_date` | `doktor_calisma_saatleri` | `doctor_id`, `work_date` |
| `idx_exam_results_record` | `tetkik_sonuclari` | `record_id` |
| `idx_medical_records_patient` | `muayene_kayitlari` | `patient_id` |
| `idx_prescriptions_patient` | `receteler` | `patient_id` |
| `uq_triage_pending_patient` | `sikayet_basvurulari` | `patient_id` |
| `idx_appointments_date_time` | `randevular` | `appointment_date`, `appointment_time` |
| `idx_appointments_schedule` | `randevular` | `schedule_id` |
| `idx_doctors_department` | `doktorlar` | `department_id` |
| `idx_medical_records_doctor_date` | `muayene_kayitlari` | `doctor_id`, `examination_date` (azalan) |
| `idx_medical_records_follow_up` | `muayene_kayitlari` | `examination_date` |
| `idx_mrd_diagnosis` | `muayene_tanilari` | `diagnosis_id` |
| `idx_prescriptions_record` | `receteler` | `record_id` |
| `idx_prescriptions_doctor` | `receteler` | `doctor_id` |
| `idx_prescription_items_prescription` | `recete_kalemleri` | `prescription_id` |
| `idx_prescription_items_medication` | `recete_kalemleri` | `medication_id` |
| `idx_med_logs_item_taken` | `ilac_kullanim_kayitlari` | `prescription_item_id`, `taken_at` |

`uq_triage_pending_patient` benzersiz ve kısmi bir indextir; yalnızca `status = 'Bekliyor'` olan satırları kapsar. Böylece bir hastanın aynı anda en fazla bir bekleyen başvurusu olur. Diğer 17 index benzersiz değildir. `idx_medical_records_follow_up` da kısmidir; yalnızca `follow_up_required` doğru olan satırları kapsar. Son 11 index `database/indexes.sql` ile eklenmiştir.

### View'lar

`database/views.sql` ile eklenmiştir. Kimlik numarası, telefon, adres ve parola özeti içermezler.

| View | İçerik |
|---|---|
| `vw_appointment_details` | Randevu, hasta, doktor, bölüm, öncelik ve durum adları |
| `vw_doctor_workload` | Doktor başına randevu sayıları |
| `vw_department_workload` | Bölüm başına doktor ve randevu sayıları |
| `vw_patient_medical_history` | Muayene geçmişi ve tanılar |
| `vw_prescription_details` | Reçeteler ve ilaç kalemleri |
| `vw_examination_results` | Tetkik sonuçları |
| `vw_follow_up_patients` | Takip gerektiren muayeneler ve sonraki randevu |
| `vw_doctor_availability` | Çalışma aralığı, kapasite ve boş yer |
| `vw_medication_usage` | İlaç kullanım özeti |

## 8. Sequence

19 sequence vardır; hepsi `bigint` türündedir, 1'den başlar ve 1 artar. Adları `<tablo>_<identity sütunu>_seq` biçimindedir, örneğin `patients_patient_id_seq`. `kullanici_rolleri` ve `muayene_tanilari` tablolarında identity sütunu yoktur.

## 9. Trigger

Hepsi etkindir ve satır başına (`FOR EACH ROW`) çalışır. Aynı tablodaki `BEFORE` trigger'ları ad sırasıyla çalışır.

| Trigger | Tablo | Zaman | Olay | Fonksiyon | Görev |
|---|---|---|---|---|---|
| `trg_check_appointment_conflict` | `randevular` | BEFORE | INSERT; UPDATE: `doctor_id`, `patient_id`, `appointment_date`, `appointment_time`, `status_id` | `fn_check_appointment_conflict` | Aynı doktora veya hastaya çakışan aktif randevuyu engeller; iptal edilen randevular sayılmaz. |
| `trg_check_appointment_date` | `randevular` | BEFORE | INSERT; UPDATE: `appointment_date`, `appointment_time` | `fn_check_appointment_date` | Geçmişe randevu verilmesini veya randevunun geçmişe taşınmasını engeller. |
| `trg_check_doctor_schedule` | `randevular` | BEFORE | INSERT; UPDATE: `doctor_id`, `schedule_id`, `appointment_date`, `appointment_time`, `status_id` | `fn_check_doctor_schedule` | Randevunun doktorun müsait bir çalışma aralığına sığmasını zorunlu kılar; boşsa `schedule_id` değerini bulup yazar. |
| `trg_update_appointment_status` | `muayene_kayitlari` | AFTER | INSERT; UPDATE: `appointment_id`, `patient_id`, `doctor_id`. Koşul: `appointment_id` dolu | `fn_update_appointment_status` | Muayene kaydının randevuyla uyuştuğunu denetler ve randevuyu "Tamamlandı" yapar. |
| `trg_validate_prescription` | `receteler` | BEFORE | INSERT; UPDATE: `record_id`, `patient_id`, `doctor_id` | `fn_validate_prescription` | Reçetedeki hasta ve doktorun muayene kaydıyla aynı olmasını zorunlu kılar. |

## 10. Fonksiyonlar

| Fonksiyon | Parametre | Dönen tür | Dil | Görev |
|---|---|---|---|---|
| `fn_appointment_slot_minutes` | – | `integer` | SQL | Randevu süresini dakika olarak döndürür (30). |
| `fn_hospital_now` | – | `timestamp without time zone` | SQL | Hastanenin yerel saatini (Europe/Istanbul) döndürür. |
| `fn_appointment_status_id` | `p_status_name text` | `bigint` | PL/pgSQL | Durum adından kimliği bulur; ad tanımlı değilse hata verir. |
| `fn_check_appointment_conflict` | – | `trigger` | PL/pgSQL | `trg_check_appointment_conflict` tarafından çağrılır (9. bölüm). |
| `fn_check_appointment_date` | – | `trigger` | PL/pgSQL | `trg_check_appointment_date` tarafından çağrılır (9. bölüm). |
| `fn_check_doctor_schedule` | – | `trigger` | PL/pgSQL | `trg_check_doctor_schedule` tarafından çağrılır (9. bölüm). |
| `fn_update_appointment_status` | – | `trigger` | PL/pgSQL | `trg_update_appointment_status` tarafından çağrılır (9. bölüm). |
| `fn_validate_prescription` | – | `trigger` | PL/pgSQL | `trg_validate_prescription` tarafından çağrılır (9. bölüm). |

## 11. Stored procedure

Hepsi PL/pgSQL ile yazılmıştır ve `COMMIT` yapmaz; işlemi çağıran taraf yönetir. `INOUT` parametresinin varsayılanı `NULL` değeridir ve oluşan kaydın kimliğini döndürür.

| Prosedür | Parametreler | Görev |
|---|---|---|
| `sp_register_patient` | `p_national_id text`, `p_first_name text`, `p_last_name text`, `p_birth_date date`, `p_gender text`, `p_phone text`, `p_email text`, `p_address text`, `INOUT p_patient_id bigint` | Yeni hasta kaydı oluşturur; aynı kimlik numarasını ve boş ad veya soyadı reddeder. |
| `sp_create_appointment` | `p_patient_id bigint`, `p_doctor_id bigint`, `p_priority_id bigint`, `p_appointment_date date`, `p_appointment_time time without time zone`, `p_reason text`, `INOUT p_appointment_id bigint` | Hasta, aktif doktor ve önceliği denetleyip "Planlandı" durumunda randevu oluşturur; uygunluğu trigger'lar denetler. |
| `sp_cancel_appointment` | `p_appointment_id bigint` | Randevuyu silmeden "İptal Edildi" yapar; tamamlanmış veya iptal edilmiş randevuyu reddeder. |
| `sp_create_medical_record` | `p_appointment_id bigint`, `p_patient_id bigint`, `p_doctor_id bigint`, `p_symptoms text`, `p_examination_notes text`, `p_follow_up_required boolean`, `INOUT p_record_id bigint` | Muayene kaydı oluşturur; randevu verilirse boş bırakılan hasta ve doktoru randevudan alır. |
| `sp_create_prescription` | `p_record_id bigint`, `p_notes text`, `p_items jsonb`, `INOUT p_prescription_id bigint` | Reçeteyi ve JSON dizisi olarak verilen ilaç kalemlerini tek işlemde oluşturur. |

## 12. Başlangıç kayıtları

Uygulama rolleri, trigger ve prosedürler de randevu durumlarını adlarıyla arar; kimlik değerleri koda yazılmamalıdır.

### `roller`

| Kimlik | Rol |
|---|---|
| 1 | ADMIN |
| 2 | DOCTOR |
| 3 | RECEPTIONIST |
| 4 | PATIENT |

### `randevu_durumlari`

| Kimlik | Durum |
|---|---|
| 5 | Planlandı |
| 6 | Onaylandı |
| 7 | Tamamlandı |
| 8 | İptal Edildi |

### `randevu_oncelikleri`

| Kimlik | Öncelik | Düzey | Açıklama |
|---|---|---|---|
| 4 | Normal | 1 | Rutin randevu |
| 5 | Öncelikli | 2 | Kısa sürede görülmesi gereken hasta |
| 6 | Acil | 3 | Acil değerlendirme gereken hasta |

### Satır sayıları

Okuma anındaki sayılardır; örnek kayıtları da içerir.

| Tablo | Satır |
|---|---|
| `randevu_oncelikleri` | 3 |
| `randevu_durumlari` | 4 |
| `randevular` | 24 |
| `bolumler` | 21 |
| `tanilar` | 26 |
| `doktor_calisma_saatleri` | 936 |
| `doktorlar` | 24 |
| `tetkik_sonuclari` | 24 |
| `tetkikler` | 24 |
| `muayene_tanilari` | 24 |
| `muayene_kayitlari` | 24 |
| `ilac_kullanim_kayitlari` | 47 |
| `ilaclar` | 24 |
| `hastalar` | 28 |
| `recete_kalemleri` | 24 |
| `receteler` | 24 |
| `roller` | 4 |
| `sikayet_basvurulari` | 20 |
| `kullanici_rolleri` | 53 |
| `kullanicilar` | 53 |

## 13. İsterlerle karşılaştırma

- Başlangıçtaki 19 tablonun adları ve `hastalar.user_id` dışındaki sütun adları `isterler.txt` ile aynıdır. Doğrulanması istenen sütunun tam adı `randevular.created_at` olarak görüldü.
- `hastalar.user_id` isterlerdeki tablo listesinde yoktur; `database/migrations/V003__add_user_id_to_patients.sql` ile eklenmiştir ve hasta kaydını kullanıcı hesabına bağlar. 28 hastanın 25 tanesinde doludur.
- `sikayet_basvurulari` tablosu isterlerde yoktur; sonradan eklenmiştir ve başlangıçtaki 19 tablonun yapısını değiştirmez.
- `hasta_etkinlestirme_kodlari` tablosu da isterlerde yoktur; personelin eklediği hastaların hesap açabilmesi için sonradan eklenmiştir.
- İsterlerdeki 5 trigger ve 5 stored procedure veritabanında vardır.
- Çakışan randevuyu `trg_check_appointment_conflict` engeller. Bunun için ayrı bir UNIQUE veya EXCLUDE kısıtı yoktur; eş zamanlı kayıtlar trigger içindeki advisory lock ile sıraya alınır. Güvence `READ COMMITTED` yalıtım düzeyi içindir.

## 14. Eksik bilgiler

Aşağıdakiler katalog okumasında sorgulanmadı ve tahmin edilmedi:

- **Eksik:** nesne sahipleri ve tablo yetkileri (GRANT)
- **Eksik:** sequence sayaçlarının güncel değeri
- **Eksik:** sütunların collation ayarı ve veritabanının karakter kodlaması
- **Eksik:** tablo ve index boyutları
