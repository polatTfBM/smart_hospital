-- Smart Hospital: ek SQL sorguları (yalnızca SELECT; hiçbir veriyi değiştirmez)
-- Önce functions.sql ve views.sql çalıştırılmalıdır.
-- pgAdmin'de tek tek seçilip çalıştırılabilir. Arama değerleri örnektir, tırnak içindeki metni değiştirin.
-- Toplu çalıştırma: psql -d smart_hospital -v ON_ERROR_STOP=1 -f queries.sql
--
-- S01-S21: isterler.txt bölüm 14'te arayüzden erişilmesi istenen sorguların SQL karşılıkları
-- S22-S30: gruplama, alt sorgu ve özet fonksiyonlarını gösteren ek analiz sorguları

-- S01. Hasta adına göre arama
-- Veritabanının harf düzeni "C" olduğu için ILIKE tek başına Ş/ş, İ/i gibi harfleri eşleştiremez;
-- translate ile Türkçe harfler sadeleştirilir. Kimlik numarası sonuçta gösterilmez.
SELECT patient_id, first_name, last_name, birth_date, gender
FROM hastalar
WHERE translate(first_name || ' ' || last_name, 'İıĞğÜüŞşÖöÇç', 'IiGgUuSsOoCc')
      ILIKE '%' || translate('arslan', 'İıĞğÜüŞşÖöÇç', 'IiGgUuSsOoCc') || '%'
ORDER BY last_name, first_name;

-- S02. Hasta kimlik numarasına göre arama
-- UNIQUE index kullanılır. Numara burada elle yazılmaz; örnek olarak zeynep.arslan hesabınınki alınır.
SELECT p.patient_id, p.first_name, p.last_name,
       left(p.national_id, 3) || '********' AS masked_national_id
FROM hastalar p
WHERE p.national_id = (SELECT p2.national_id
                       FROM hastalar p2
                       INNER JOIN kullanicilar u ON u.user_id = p2.user_id
                       WHERE u.username = 'zeynep.arslan');

-- S03. Doktor adına göre arama
SELECT d.doctor_id, d.first_name || ' ' || d.last_name AS doctor_name, d.specialization, dep.department_name
FROM doktorlar d
INNER JOIN bolumler dep ON dep.department_id = d.department_id
WHERE translate(d.first_name || ' ' || d.last_name, 'İıĞğÜüŞşÖöÇç', 'IiGgUuSsOoCc')
      ILIKE '%' || translate('aksoy', 'İıĞğÜüŞşÖöÇç', 'IiGgUuSsOoCc') || '%'
ORDER BY doctor_name;

-- S04. Bölüme göre doktor listeleme
SELECT dep.department_name, d.first_name || ' ' || d.last_name AS doctor_name, d.specialization
FROM bolumler dep
INNER JOIN doktorlar d ON d.department_id = dep.department_id
WHERE dep.department_name = 'Kardiyoloji'
ORDER BY doctor_name;

-- S05. Doktora göre randevu listeleme
SELECT v.appointment_date, v.appointment_time, v.patient_name, v.priority_name, v.status_name
FROM vw_appointment_details v
INNER JOIN doktorlar d ON d.doctor_id = v.doctor_id
INNER JOIN kullanicilar u   ON u.user_id = d.user_id
WHERE u.username = 'dr.tarik.bozkurt'
ORDER BY v.appointment_date, v.appointment_time;

-- S06. Tarihe göre randevu listeleme (bugün ve sonraki 7 gün)
SELECT appointment_date, appointment_time, patient_name, doctor_name, department_name, status_name
FROM vw_appointment_details
WHERE appointment_date BETWEEN fn_hospital_now()::date AND fn_hospital_now()::date + 7
ORDER BY appointment_date, appointment_time, doctor_name;

-- S07. Önceliğe göre randevu listeleme (önce en acil olan)
SELECT priority_name, appointment_date, appointment_time, patient_name, doctor_name
FROM vw_appointment_details
WHERE priority_name IN ('Acil', 'Öncelikli')
ORDER BY priority_level DESC, appointment_date, appointment_time;

-- S08. Randevu durumuna göre filtreleme (sonuçlanmamış randevular)
SELECT status_name, appointment_date, appointment_time, patient_name, doctor_name
FROM vw_appointment_details
WHERE status_name IN ('Planlandı', 'Onaylandı')
ORDER BY status_name, appointment_date, appointment_time;

-- S09. En yoğun doktorlar (iptaller sayılmaz, eşit sayıda olanlar aynı sırayı alır)
SELECT rank() OVER (ORDER BY active_appointments DESC) AS rank_no,
       doctor_name, department_name, active_appointments, distinct_patients
FROM vw_doctor_workload
WHERE active_appointments > 0
ORDER BY rank_no, doctor_name
LIMIT 10;

-- S10. En yoğun bölümler
SELECT rank() OVER (ORDER BY active_appointments DESC) AS rank_no,
       department_name, doctor_count, active_appointments
FROM vw_department_workload
WHERE active_appointments > 0
ORDER BY rank_no, department_name
LIMIT 10;

-- S11. Günlük randevu sayıları (randevusu olmayan gün de sıfırla gelir)
SELECT day::date AS appointment_day, count(v.appointment_id) AS total
FROM generate_series(fn_hospital_now()::date, fn_hospital_now()::date + 13, interval '1 day') AS day
LEFT JOIN vw_appointment_details v
       ON v.appointment_date = day::date AND v.status_name <> 'İptal Edildi'
GROUP BY day
ORDER BY day;

-- S12. Haftalık randevu sayıları (hafta pazartesi başlar)
SELECT date_trunc('week', appointment_date)::date AS week_start,
       count(*) AS total,
       count(*) FILTER (WHERE status_name = 'İptal Edildi') AS cancelled
FROM vw_appointment_details
GROUP BY week_start
ORDER BY week_start;

-- S13. Aylık hasta kayıtları (son 12 ay)
SELECT to_char(month, 'YYYY-MM') AS month, count(p.patient_id) AS new_patients
FROM generate_series(date_trunc('month', fn_hospital_now()) - interval '11 months',
                     date_trunc('month', fn_hospital_now()), interval '1 month') AS month
LEFT JOIN hastalar p ON p.created_at >= month AND p.created_at < month + interval '1 month'
GROUP BY month
ORDER BY month;

-- S14. İptal edilen randevular
SELECT appointment_date, appointment_time, patient_name, doctor_name, reason
FROM vw_appointment_details
WHERE status_name = 'İptal Edildi'
ORDER BY appointment_date, appointment_time;

-- S15. Tamamlanan randevular ve bağlı muayene kaydı
SELECT v.appointment_date, v.appointment_time, v.patient_name, v.doctor_name, m.record_id
FROM vw_appointment_details v
LEFT JOIN muayene_kayitlari m ON m.appointment_id = v.appointment_id
WHERE v.status_name = 'Tamamlandı'
ORDER BY v.appointment_date, v.appointment_time;

-- S16. Doktor müsaitlik bilgileri (önümüzdeki 7 gün, boş yeri olanlar)
SELECT work_date, doctor_name, department_name, start_time, end_time, capacity, booked, free_slots
FROM vw_doctor_availability
WHERE work_date BETWEEN fn_hospital_now()::date + 1 AND fn_hospital_now()::date + 7
  AND free_slots > 0
ORDER BY work_date, department_name, doctor_name, start_time;

-- S17. Hasta muayene geçmişi
SELECT h.examination_date::date AS examination_day, h.doctor_name, h.department_name, h.diagnoses, h.follow_up_required
FROM vw_patient_medical_history h
INNER JOIN hastalar p ON p.patient_id = h.patient_id
INNER JOIN kullanicilar u    ON u.user_id = p.user_id
WHERE u.username = 'zeynep.arslan'
ORDER BY h.examination_date DESC;

-- S18. Hasta reçete geçmişi
SELECT v.prescription_id, v.prescription_date::date AS prescription_day, v.medication_name, v.dosage, v.frequency, v.duration_days
FROM vw_prescription_details v
INNER JOIN hastalar p ON p.patient_id = v.patient_id
INNER JOIN kullanicilar u    ON u.user_id = p.user_id
WHERE u.username = 'zeynep.arslan'
ORDER BY v.prescription_date DESC, v.medication_name;

-- S19. Tetkik sonuçları
SELECT v.result_date::date AS result_day, v.examination_name, v.examination_type, v.result_value
FROM vw_examination_results v
INNER JOIN hastalar p ON p.patient_id = v.patient_id
INNER JOIN kullanicilar u    ON u.user_id = p.user_id
WHERE u.username = 'zeynep.arslan'
ORDER BY v.result_date DESC, v.examination_name;

-- S20. Takip gerektiren hastalar (sonraki randevusu olmayanlar önce)
SELECT patient_name, doctor_name, examination_date::date AS examination_day,
       CASE WHEN next_appointment IS NULL THEN 'Randevu yok'
            ELSE to_char(next_appointment, 'DD.MM.YYYY HH24:MI') END AS next_appointment
FROM vw_follow_up_patients
ORDER BY (next_appointment IS NOT NULL), examination_date, patient_name;

-- S21. İlaç kullanım kayıtları (en çok atlanan ilaçlar önce)
SELECT patient_name, medication_name, taken_count, skipped_count, taken_percent
FROM vw_medication_usage
WHERE taken_count + skipped_count > 0
ORDER BY skipped_count DESC, patient_name, medication_name;

-- S22. Ortalamanın üzerinde randevusu olan doktorlar (GROUP BY, HAVING, alt sorgu)
-- Ortalama, randevusu olmayan doktorlar da hesaba katılarak alınır.
SELECT d.first_name || ' ' || d.last_name AS doctor_name, count(*) AS total
FROM randevular a
INNER JOIN doktorlar d ON d.doctor_id = a.doctor_id
GROUP BY d.doctor_id, d.first_name, d.last_name
HAVING count(*) > (SELECT count(a2.appointment_id)::numeric / count(DISTINCT d2.doctor_id)
                   FROM doktorlar d2
                   LEFT JOIN randevular a2 ON a2.doctor_id = d2.doctor_id)
ORDER BY total DESC, doctor_name;

-- S23. En çok yazılan ilaçlar ve kullanım süreleri (COUNT, SUM, AVG, MIN, MAX)
SELECT med.medication_name,
       count(*)                      AS prescribed_count,
       sum(i.duration_days)          AS total_days,
       round(avg(i.duration_days), 1) AS average_days,
       min(i.duration_days)          AS shortest,
       max(i.duration_days)          AS longest
FROM recete_kalemleri i
INNER JOIN ilaclar med ON med.medication_id = i.medication_id
GROUP BY med.medication_id, med.medication_name
ORDER BY prescribed_count DESC, total_days DESC, med.medication_name
LIMIT 10;

-- S24. En sık konan tanılar ve kaç farklı hastada görüldüğü (COUNT DISTINCT)
SELECT dg.diagnosis_code, dg.diagnosis_name,
       count(*) AS record_count,
       count(DISTINCT m.patient_id) AS patient_count
FROM muayene_tanilari mrd
INNER JOIN tanilar dg      ON dg.diagnosis_id = mrd.diagnosis_id
INNER JOIN muayene_kayitlari m ON m.record_id = mrd.record_id
GROUP BY dg.diagnosis_id, dg.diagnosis_code, dg.diagnosis_name
ORDER BY record_count DESC, dg.diagnosis_code
LIMIT 10;

-- S25. Hastaların yaş grubu ve cinsiyete göre dağılımı (CASE WHEN)
SELECT CASE WHEN age_years < 18 THEN '0-17'
            WHEN age_years < 40 THEN '18-39'
            WHEN age_years < 65 THEN '40-64'
            ELSE '65+' END AS age_group,
       count(*) FILTER (WHERE gender = 'Kadın') AS female,
       count(*) FILTER (WHERE gender = 'Erkek') AS male,
       count(*) AS total
FROM (SELECT gender,
             extract(year FROM age(fn_hospital_now()::date, birth_date))::integer AS age_years
      FROM hastalar) p
GROUP BY age_group
ORDER BY age_group;

-- S26. Bölümlere göre iptal oranı
SELECT department_name,
       active_appointments + cancelled_appointments AS total,
       cancelled_appointments AS cancelled,
       round(100.0 * cancelled_appointments / (active_appointments + cancelled_appointments), 1) AS cancel_percent
FROM vw_department_workload
WHERE cancelled_appointments > 0
ORDER BY cancel_percent DESC, department_name;

-- S27. Muayene kaydı olup ileri tarihli açık randevusu bulunmayan hastalar (EXISTS, NOT EXISTS)
SELECT p.patient_id, p.first_name || ' ' || p.last_name AS patient_name
FROM hastalar p
WHERE EXISTS (SELECT 1 FROM muayene_kayitlari m WHERE m.patient_id = p.patient_id)
  AND NOT EXISTS (SELECT 1
                  FROM randevular a
                  INNER JOIN randevu_durumlari st ON st.status_id = a.status_id
                  WHERE a.patient_id = p.patient_id
                    AND st.status_name IN ('Planlandı', 'Onaylandı')
                    AND a.appointment_date + a.appointment_time >= fn_hospital_now())
ORDER BY patient_name;

-- S28. Şu an randevu alınabilen bölümler (DISTINCT)
SELECT DISTINCT department_name
FROM vw_doctor_availability
WHERE work_date > fn_hospital_now()::date AND free_slots > 0
ORDER BY department_name;

-- S29. Şikâyet başvurularının aciliyete göre durumu ve ortalama sonuçlanma süresi
SELECT urgency,
       count(*) AS total,
       count(*) FILTER (WHERE status = 'Bekliyor') AS pending,
       round((avg(extract(epoch FROM resolved_at - created_at)) / 3600)::numeric, 1) AS average_hours
FROM sikayet_basvurulari
GROUP BY urgency
ORDER BY CASE urgency WHEN 'Acil' THEN 1 WHEN 'Ciddi' THEN 2 ELSE 3 END;

-- S30. Rollere göre kullanıcı sayıları (çoka-çok ilişki)
SELECT r.role_name,
       count(u.user_id) AS total,
       count(u.user_id) FILTER (WHERE u.is_active) AS active
FROM roller r
LEFT JOIN kullanici_rolleri ur ON ur.role_id = r.role_id
LEFT JOIN kullanicilar u       ON u.user_id = ur.user_id
GROUP BY r.role_id, r.role_name
ORDER BY r.role_id;
