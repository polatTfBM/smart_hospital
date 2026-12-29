-- 21 tablonun adını Türkçeye çevirir. Satırlar, sütunlar, anahtarlar, indexler ve trigger'lar korunur;
-- view'lar yeni adları kendiliğinden izler. Sütun, kısıt, index ve sequence adları değişmez.
-- Fonksiyon ve prosedür gövdeleri tablo adını metin olarak tuttuğu için aynı işlemde yeniden tanımlanmalıdır.
-- Çalıştırma (proje klasöründe, uygulama kapalıyken; hepsi tek işlemdir, hata olursa hiçbiri uygulanmaz):
--   psql -d smart_hospital -X -v ON_ERROR_STOP=1 --single-transaction \
--     -f database/migrations/V006__rename_tables_to_turkish.sql \
--     -f database/functions.sql -f database/triggers.sql -f database/procedures.sql
-- Geri alma: database/rollback/V006__restore_english_table_names.sql
-- V003, V004 ve V005 bu geçişten önce çalıştığı için eski adları kullanır; yeniden çalıştırılmaz.

ALTER TABLE public.roles                          RENAME TO roller;
ALTER TABLE public.users                          RENAME TO kullanicilar;
ALTER TABLE public.user_roles                     RENAME TO kullanici_rolleri;
ALTER TABLE public.departments                    RENAME TO bolumler;
ALTER TABLE public.doctors                        RENAME TO doktorlar;
ALTER TABLE public.doctor_schedules               RENAME TO doktor_calisma_saatleri;
ALTER TABLE public.patients                       RENAME TO hastalar;
ALTER TABLE public.appointment_priorities         RENAME TO randevu_oncelikleri;
ALTER TABLE public.appointment_statuses           RENAME TO randevu_durumlari;
ALTER TABLE public.appointments                   RENAME TO randevular;
ALTER TABLE public.medical_records                RENAME TO muayene_kayitlari;
ALTER TABLE public.diagnoses                      RENAME TO tanilar;
ALTER TABLE public.medical_record_diagnoses       RENAME TO muayene_tanilari;
ALTER TABLE public.examinations                   RENAME TO tetkikler;
ALTER TABLE public.examination_results            RENAME TO tetkik_sonuclari;
ALTER TABLE public.medications                    RENAME TO ilaclar;
ALTER TABLE public.prescriptions                  RENAME TO receteler;
ALTER TABLE public.prescription_items             RENAME TO recete_kalemleri;
ALTER TABLE public.medication_administration_logs RENAME TO ilac_kullanim_kayitlari;
ALTER TABLE public.triage_requests                RENAME TO sikayet_basvurulari;
ALTER TABLE public.patient_activation_codes       RENAME TO hasta_etkinlestirme_kodlari;
