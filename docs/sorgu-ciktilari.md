# Ek SQL sorgularının örnek çıktıları

- **Kaynak sorgular:** `database/queries.sql`
- **Veri:** 27.12.2026 tarihinde örnek kayıtlarla kurulan geçici veritabanı. Bütün kişiler ve sonuçlar uydurmadır.
- Her sorgunun en fazla ilk 8 satırı gösterilir; satır sayısı sorgunun tamamına aittir.
- Sorgular aynı gün gerçek veritabanında da salt okunur oturumda hatasız çalıştırıldı. Oradaki sayılar, örnek olmayan kayıtlar yüzünden farklıdır.

## S01. Hasta adına göre arama

| patient_id | first_name | last_name | birth_date | gender |
|---|---|---|---|---|
| 36 | Zeynep | Arslan | 1991-03-12 | Kadın |

Toplam satır: 1

## S02. Hasta kimlik numarasına göre arama

| patient_id | first_name | last_name | masked_national_id |
|---|---|---|---|
| 36 | Zeynep | Arslan | 219******** |

Toplam satır: 1

## S03. Doktor adına göre arama

| doctor_id | doctor_name | specialization | department_name |
|---|---|---|---|
| 30 | Elif Aksoy | Aile Hekimliği Uzmanı | Aile Hekimliği |

Toplam satır: 1

## S04. Bölüme göre doktor listeleme

| department_name | doctor_name | specialization |
|---|---|---|
| Kardiyoloji | Gökçe Tuncer | Girişimsel Kardiyoloji |
| Kardiyoloji | Levent Karaca | Kardiyoloji Uzmanı |

Toplam satır: 2

## S05. Doktora göre randevu listeleme

| appointment_date | appointment_time | patient_name | priority_name | status_name |
|---|---|---|---|---|
| 2026-12-29 | 14:00:00 | Emirhan Aydın | Normal | İptal Edildi |

Toplam satır: 1

## S06. Tarihe göre randevu listeleme (bugün ve sonraki 7 gün)

| appointment_date | appointment_time | patient_name | doctor_name | department_name | status_name |
|---|---|---|---|---|---|
| 2026-12-29 | 09:00:00 | Ayşenur Polat | Esra Koçak | Göz Hastalıkları | Onaylandı |
| 2026-12-29 | 13:30:00 | Merve Aydoğan | Bülent Sarı | Nöroloji | Onaylandı |
| 2026-12-29 | 14:00:00 | Emirhan Aydın | Tarık Bozkurt | Ortopedi ve Travmatoloji | İptal Edildi |
| 2026-12-29 | 14:30:00 | Sevgi Kara | Haluk Özer | Üroloji | Onaylandı |
| 2026-12-30 | 10:30:00 | Recep Güneş | Sibel Korkmaz | Göğüs Hastalıkları | Onaylandı |
| 2026-12-30 | 11:00:00 | Derya Şen | Zeliha Acar | Kadın Hastalıkları ve Doğum | Planlandı |
| 2026-12-30 | 13:00:00 | Tuğba Özdemir | Kemal Uçar | Gastroenteroloji | Planlandı |
| 2026-12-30 | 13:30:00 | Eylül Naz Sönmez | Berk Şimşek | Çocuk Sağlığı ve Hastalıkları | Onaylandı |

Toplam satır: 11

## S07. Önceliğe göre randevu listeleme (önce en acil olan)

| priority_name | appointment_date | appointment_time | patient_name | doctor_name |
|---|---|---|---|---|
| Öncelikli | 2026-12-29 | 09:00:00 | Ayşenur Polat | Esra Koçak |
| Öncelikli | 2026-12-29 | 13:30:00 | Merve Aydoğan | Bülent Sarı |
| Öncelikli | 2026-12-29 | 14:30:00 | Sevgi Kara | Haluk Özer |
| Öncelikli | 2026-12-30 | 10:30:00 | Recep Güneş | Sibel Korkmaz |
| Öncelikli | 2026-12-30 | 11:00:00 | Derya Şen | Zeliha Acar |
| Öncelikli | 2026-12-30 | 13:00:00 | Tuğba Özdemir | Kemal Uçar |
| Öncelikli | 2026-12-31 | 09:30:00 | İbrahim Koç | Gökçe Tuncer |
| Öncelikli | 2027-01-04 | 13:00:00 | Hasan Öztürk | Ferhat Aslan |

Toplam satır: 8

## S08. Randevu durumuna göre filtreleme (sonuçlanmamış randevular)

| status_name | appointment_date | appointment_time | patient_name | doctor_name |
|---|---|---|---|---|
| Onaylandı | 2026-12-29 | 09:00:00 | Ayşenur Polat | Esra Koçak |
| Onaylandı | 2026-12-29 | 13:30:00 | Merve Aydoğan | Bülent Sarı |
| Onaylandı | 2026-12-29 | 14:30:00 | Sevgi Kara | Haluk Özer |
| Onaylandı | 2026-12-30 | 10:30:00 | Recep Güneş | Sibel Korkmaz |
| Onaylandı | 2026-12-30 | 13:30:00 | Eylül Naz Sönmez | Berk Şimşek |
| Onaylandı | 2026-12-31 | 09:00:00 | Beyza Avcı | Gamze Tekin |
| Onaylandı | 2026-12-31 | 09:30:00 | İbrahim Koç | Gökçe Tuncer |
| Onaylandı | 2027-01-04 | 13:00:00 | Hasan Öztürk | Ferhat Aslan |

Toplam satır: 27

## S09. En yoğun doktorlar (iptaller sayılmaz, eşit sayıda olanlar aynı sırayı alır)

| rank_no | doctor_name | department_name | active_appointments | distinct_patients |
|---|---|---|---|---|
| 1 | Aslı Duman | Fizik Tedavi ve Rehabilitasyon | 2 | 2 |
| 1 | Bülent Sarı | Nöroloji | 2 | 2 |
| 1 | Esra Koçak | Göz Hastalıkları | 2 | 2 |
| 1 | Ferhat Aslan | Endokrinoloji | 2 | 2 |
| 1 | Hülya Erdem | İç Hastalıkları | 2 | 2 |
| 1 | Kemal Uçar | Gastroenteroloji | 2 | 2 |
| 1 | Seda Güler | Dermatoloji | 2 | 2 |
| 1 | Sibel Korkmaz | Göğüs Hastalıkları | 2 | 2 |

Toplam satır: 10

## S10. En yoğun bölümler

| rank_no | department_name | doctor_count | active_appointments |
|---|---|---|---|
| 1 | İç Hastalıkları | 2 | 3 |
| 2 | Dermatoloji | 1 | 2 |
| 2 | Endokrinoloji | 1 | 2 |
| 2 | Fizik Tedavi ve Rehabilitasyon | 1 | 2 |
| 2 | Gastroenteroloji | 1 | 2 |
| 2 | Göz Hastalıkları | 1 | 2 |
| 2 | Göğüs Hastalıkları | 1 | 2 |
| 2 | Kadın Hastalıkları ve Doğum | 1 | 2 |

Toplam satır: 10

## S11. Günlük randevu sayıları (randevusu olmayan gün de sıfırla gelir)

| appointment_day | total |
|---|---|
| 2026-12-27 | 0 |
| 2026-12-28 | 0 |
| 2026-12-29 | 3 |
| 2026-12-30 | 4 |
| 2026-12-31 | 3 |
| 2027-01-01 | 0 |
| 2027-01-02 | 0 |
| 2027-01-03 | 0 |

Toplam satır: 14

## S12. Haftalık randevu sayıları (hafta pazartesi başlar)

| week_start | total | cancelled |
|---|---|---|
| 2026-12-28 | 11 | 1 |
| 2027-01-04 | 10 | 2 |
| 2027-01-11 | 7 | 0 |
| 2027-01-18 | 2 | 0 |

Toplam satır: 4

## S13. Aylık hasta kayıtları (son 12 ay)

| month | new_patients |
|---|---|
| 2026-01 | 0 |
| 2026-02 | 0 |
| 2026-03 | 0 |
| 2026-04 | 0 |
| 2026-05 | 0 |
| 2026-06 | 0 |
| 2026-07 | 0 |
| 2026-08 | 13 |

Toplam satır: 12

## S14. İptal edilen randevular

| appointment_date | appointment_time | patient_name | doctor_name | reason |
|---|---|---|---|---|
| 2026-12-29 | 14:00:00 | Emirhan Aydın | Tarık Bozkurt | Ayak bileği kontrolü |
| 2027-01-04 | 14:00:00 | Gülşah Toprak | Elif Aksoy | Alerji ilacı yenileme |
| 2027-01-05 | 14:00:00 | Ali Eymen Bulut | Berk Şimşek | Boğaz ağrısı kontrolü |

Toplam satır: 3

## S15. Tamamlanan randevular ve bağlı muayene kaydı

| appointment_date | appointment_time | patient_name | doctor_name | record_id |
|---|---|---|---|---|

Toplam satır: 0

## S16. Doktor müsaitlik bilgileri (önümüzdeki 7 gün, boş yeri olanlar)

| work_date | doctor_name | department_name | start_time | end_time | capacity | booked | free_slots |
|---|---|---|---|---|---|---|---|
| 2026-12-28 | Elif Aksoy | Aile Hekimliği | 13:00:00 | 17:00:00 | 8 | 0 | 8 |
| 2026-12-28 | Murat Çetin | Aile Hekimliği | 09:00:00 | 12:00:00 | 6 | 0 | 6 |
| 2026-12-28 | Gamze Tekin | Ağız ve Diş Sağlığı | 09:00:00 | 12:00:00 | 6 | 0 | 6 |
| 2026-12-28 | Seda Güler | Dermatoloji | 09:00:00 | 12:00:00 | 6 | 0 | 6 |
| 2026-12-28 | Ferhat Aslan | Endokrinoloji | 13:00:00 | 17:00:00 | 8 | 0 | 8 |
| 2026-12-28 | Cihan Turan | Enfeksiyon Hastalıkları | 13:00:00 | 17:00:00 | 8 | 0 | 8 |
| 2026-12-28 | Aslı Duman | Fizik Tedavi ve Rehabilitasyon | 09:00:00 | 12:00:00 | 6 | 0 | 6 |
| 2026-12-28 | Kemal Uçar | Gastroenteroloji | 13:00:00 | 17:00:00 | 8 | 0 | 8 |

Toplam satır: 96

## S17. Hasta muayene geçmişi

| examination_day | doctor_name | department_name | diagnoses | follow_up_required |
|---|---|---|---|---|
| 2026-12-15 | Elif Aksoy | Aile Hekimliği | J00 Akut nazofarenjit (soğuk algınlığı) | hayır |
| 2026-09-23 | Hülya Erdem | İç Hastalıkları | D50 Demir eksikliği anemisi | evet |

Toplam satır: 2

## S18. Hasta reçete geçmişi

| prescription_id | prescription_day | medication_name | dosage | frequency | duration_days |
|---|---|---|---|---|---|
| 31 | 2026-12-15 | Parasetamol 500 mg | 500 mg | Günde 3 | 5 |
| 32 | 2026-09-23 | Demir sülfat 80 mg | 80 mg | Günde 1 | 60 |

Toplam satır: 2

## S19. Tetkik sonuçları

| result_day | examination_name | examination_type | result_value |
|---|---|---|---|
| 2026-12-16 | CRP | Laboratuvar | 3 mg/L |
| 2026-09-24 | Ferritin | Laboratuvar | 8 ng/mL |

Toplam satır: 2

## S20. Takip gerektiren hastalar (sonraki randevusu olmayanlar önce)

| patient_name | doctor_name | examination_day | next_appointment |
|---|---|---|---|
| Zeynep Arslan | Hülya Erdem | 2026-09-23 | 06.01.2027 13:30 |
| Osman Erdoğdu | Sibel Korkmaz | 2026-10-22 | 11.01.2027 11:30 |
| Hatice Çelik | Ferhat Aslan | 2026-10-23 | 18.01.2027 15:30 |
| Nurgül Ünal | Zeliha Acar | 2026-10-30 | 13.01.2027 09:30 |
| Fatma Kaplan | Tamer Doğan | 2026-11-05 | 07.01.2027 15:00 |
| İbrahim Koç | Gökçe Tuncer | 2026-11-10 | 31.12.2026 09:30 |
| Gizem Kılınç | Nurcan Bayram | 2026-11-13 | 12.01.2027 09:30 |
| Hasan Öztürk | Ferhat Aslan | 2026-11-16 | 04.01.2027 13:00 |

Toplam satır: 20

## S21. İlaç kullanım kayıtları (en çok atlanan ilaçlar önce)

| patient_name | medication_name | taken_count | skipped_count | taken_percent |
|---|---|---|---|---|
| Ali Eymen Bulut | Parasetamol 500 mg | 2 | 1 | 66.7 |
| Beyza Avcı | Klorheksidin gargara | 2 | 1 | 66.7 |
| Büşra Şahin | Benzoil peroksit jel | 2 | 1 | 66.7 |
| Gizem Kılınç | Sertralin 50 mg | 2 | 1 | 66.7 |
| Gülşah Toprak | Setirizin 10 mg | 2 | 1 | 66.7 |
| Hasan Öztürk | Metformin 850 mg | 2 | 1 | 66.7 |
| Hasan Öztürk | Metformin 850 mg | 2 | 1 | 66.7 |
| Kadir Ergün | Pantoprazol 40 mg | 2 | 1 | 66.7 |

Toplam satır: 33

## S22. Ortalamanın üzerinde randevusu olan doktorlar (GROUP BY, HAVING, alt sorgu)

| doctor_name | total |
|---|---|
| Aslı Duman | 2 |
| Berk Şimşek | 2 |
| Bülent Sarı | 2 |
| Esra Koçak | 2 |
| Ferhat Aslan | 2 |
| Hülya Erdem | 2 |
| Kemal Uçar | 2 |
| Seda Güler | 2 |

Toplam satır: 10

## S23. En çok yazılan ilaçlar ve kullanım süreleri (COUNT, SUM, AVG, MIN, MAX)

| medication_name | prescribed_count | total_days | average_days | shortest | longest |
|---|---|---|---|---|---|
| Amlodipin 5 mg | 3 | 90 | 30.0 | 30 | 30 |
| Parasetamol 500 mg | 3 | 18 | 6.0 | 3 | 10 |
| Demir sülfat 80 mg | 2 | 120 | 60.0 | 60 | 60 |
| Metformin 850 mg | 2 | 60 | 30.0 | 30 | 30 |
| Pantoprazol 40 mg | 2 | 56 | 28.0 | 28 | 28 |
| Salbutamol inhaler | 2 | 40 | 20.0 | 10 | 30 |
| Diklofenak jel | 2 | 28 | 14.0 | 14 | 14 |
| Benzoil peroksit jel | 1 | 60 | 60.0 | 60 | 60 |

Toplam satır: 10

## S24. En sık konan tanılar ve kaç farklı hastada görüldüğü (COUNT DISTINCT)

| diagnosis_code | diagnosis_name | record_count | patient_count |
|---|---|---|---|
| I10 | Esansiyel hipertansiyon | 3 | 2 |
| D50 | Demir eksikliği anemisi | 2 | 2 |
| E11 | Tip 2 diyabet | 2 | 1 |
| J00 | Akut nazofarenjit (soğuk algınlığı) | 2 | 2 |
| K21 | Gastroözofageal reflü | 2 | 2 |
| M17 | Diz kireçlenmesi | 2 | 2 |
| A09 | Akut gastroenterit | 1 | 1 |
| E03 | Hipotiroidi | 1 | 1 |

Toplam satır: 10

## S25. Hastaların yaş grubu ve cinsiyete göre dağılımı (CASE WHEN)

| age_group | female | male | total |
|---|---|---|---|
| 0-17 | 1 | 1 | 2 |
| 18-39 | 10 | 3 | 13 |
| 40-64 | 4 | 6 | 10 |
| 65+ | 2 | 3 | 5 |

Toplam satır: 4

## S26. Bölümlere göre iptal oranı

| department_name | total | cancelled | cancel_percent |
|---|---|---|---|
| Aile Hekimliği | 1 | 1 | 100.0 |
| Ortopedi ve Travmatoloji | 1 | 1 | 100.0 |
| Çocuk Sağlığı ve Hastalıkları | 2 | 1 | 50.0 |

Toplam satır: 3

## S27. Muayene kaydı olup ileri tarihli açık randevusu bulunmayan hastalar (EXISTS, NOT EXISTS)

| patient_id | patient_name |
|---|---|
| 52 | Ali Eymen Bulut |
| 41 | Emirhan Aydın |
| 59 | Gülşah Toprak |

Toplam satır: 3

## S28. Şu an randevu alınabilen bölümler (DISTINCT)

| department_name |
|---|
| Aile Hekimliği |
| Ağız ve Diş Sağlığı |
| Dermatoloji |
| Endokrinoloji |
| Enfeksiyon Hastalıkları |
| Fizik Tedavi ve Rehabilitasyon |
| Gastroenteroloji |
| Genel Cerrahi |

Toplam satır: 21

## S29. Şikâyet başvurularının aciliyete göre durumu ve ortalama sonuçlanma süresi

| urgency | total | pending | average_hours |
|---|---|---|---|
| Acil | 2 | 1 | 1.2 |
| Ciddi | 13 | 4 | 1.0 |
| Belirsiz | 5 | 2 | 6.0 |

Toplam satır: 3

## S30. Rollere göre kullanıcı sayıları (çoka-çok ilişki)

| role_name | total | active |
|---|---|---|
| ADMIN | 1 | 1 |
| DOCTOR | 24 | 24 |
| RECEPTIONIST | 4 | 4 |
| PATIENT | 30 | 30 |

Toplam satır: 4
