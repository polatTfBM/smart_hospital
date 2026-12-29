-- Uydurma örnek şikâyet başvuruları (20 kayıt). sample-data.sql ve V004 geçişinden sonra çalışır.
CREATE TEMP TABLE s_request (no int, national_id text, department text, complaint text, severity text, days int, urgency text,
                             evaluation text, status text, note text) ON COMMIT DROP;
INSERT INTO s_request VALUES
    (1, '43954993572', 'Kardiyoloji', 'Merdiven çıkınca kalbim hızlı çarpıyor', 'Orta', 5, 'Ciddi', 'Değerlendirme gerektiren belirti: Çarpıntı.', 'Bekliyor', NULL),
    (2, '96047395385', NULL, 'Birkaç gündür kendimi tuhaf hissediyorum, tam anlatamıyorum', 'Hafif', 4, 'Belirsiz', 'Şikâyet bilinen basit durumlardan biriyle eşleşmedi.', 'Bekliyor', NULL),
    (3, '95026479595', NULL, 'Göğsümde baskı var, sol koluma vuruyor', 'Şiddetli', 0, 'Acil', 'Acil olabilecek belirti: Göğüs ağrısı veya baskısı.', 'Bekliyor', NULL),
    (4, '76683199562', 'Nöroloji', 'Sağ elimde uyuşma oluyor, bardağı düşürüyorum', 'Orta', 10, 'Ciddi', 'Değerlendirme gerektiren belirti: Uyuşma veya güç kaybı.', 'Bekliyor', NULL),
    (5, '98089406242', 'Nöroloji', 'Başım ağrıyor ve dişim ağrıyor', 'Orta', 3, 'Belirsiz', 'Belirtiler birden fazla bölüme uyuyor.', 'Bekliyor', NULL),
    (6, '74344456430', 'Aile Hekimliği', 'Burnum akıyor, iki aydır geçmedi', 'Hafif', 60, 'Ciddi', 'Şikâyet beklenenden uzun sürmüş (60 gün).', 'Bekliyor', NULL),
    (7, '99541856969', 'Genel Cerrahi', 'Koltuk altımda yumru fark ettim', 'Hafif', 14, 'Ciddi', 'Değerlendirme gerektiren belirti: Ele gelen kitle.', 'Bekliyor', NULL),
    (8, '18547427713', NULL, 'Göz kapağım bir haftadır seğiriyor', 'Hafif', 7, 'Belirsiz', 'Şikâyet bilinen basit durumlardan biriyle eşleşmedi.', 'Bekliyor', NULL),
    (9, '20440257040', 'Üroloji', 'Sabah idrarımda kan gördüm', 'Orta', 1, 'Ciddi', 'Değerlendirme gerektiren belirti: İdrarda kan.', 'Yönlendirildi', NULL),
    (10, '73117213039', 'Gastroenteroloji', 'Midem çok kötü ağrıyor', 'Şiddetli', 2, 'Ciddi', 'Hasta şikâyetini şiddetli olarak belirtti.', 'Yönlendirildi', NULL),
    (11, '36642442780', 'Nöroloji', 'Dünden beri çift görüyorum', 'Orta', 1, 'Ciddi', 'Değerlendirme gerektiren belirti: Uyuşma veya güç kaybı.', 'Yönlendirildi', NULL),
    (12, '92398863555', 'Kadın Hastalıkları ve Doğum', 'Hamileyim, iki gündür başım ağrıyor', 'Orta', 2, 'Ciddi', 'Değerlendirme gerektiren belirti: Gebelik.', 'Yönlendirildi', NULL),
    (13, '11061807713', NULL, 'Ayaklarım akşamları şişiyor', 'Hafif', 20, 'Belirsiz', 'Şikâyet bilinen basit durumlardan biriyle eşleşmedi.', 'Yönlendirildi', NULL),
    (14, '39855082576', 'Göz Hastalıkları', 'Gözüm çok kızardı ve batıyor', 'Şiddetli', 1, 'Ciddi', 'Hasta şikâyetini şiddetli olarak belirtti.', 'Yönlendirildi', NULL),
    (15, '13728847559', 'Göğüs Hastalıkları', 'Bir aydır öksürüyorum', 'Orta', 30, 'Ciddi', 'Şikâyet beklenenden uzun sürmüş (30 gün).', 'Yönlendirildi', NULL),
    (16, '21154357777', NULL, 'Sigarayı bırakmak istiyorum', 'Hafif', 0, 'Belirsiz', 'Şikâyet bilinen basit durumlardan biriyle eşleşmedi.', 'Kapatıldı', 'Telefonla görüşüldü, sigara bırakma polikliniği hakkında bilgi verildi.'),
    (17, '31304977640', 'Çocuk Sağlığı ve Hastalıkları', 'Oğlumun ateşi 39 derece, düşmüyor', 'Orta', 1, 'Ciddi', 'Değerlendirme gerektiren belirti: Düşmeyen veya yüksek ateş.', 'Kapatıldı', 'Aile arandı, çocuk acil servise yönlendirildi.'),
    (18, '60553511112', 'Ağız ve Diş Sağlığı', 'Düştüm, ön dişim kırıldı', 'Orta', 0, 'Ciddi', 'Değerlendirme gerektiren belirti: Kırık şüphesi.', 'Kapatıldı', 'Hasta aynı gün diş polikliniğine çağrıldı.'),
    (19, '68787818295', NULL, 'Nefes almakta zorlanıyorum', 'Şiddetli', 0, 'Acil', 'Acil olabilecek belirti: Nefes almada güçlük.', 'Kapatıldı', 'Hasta arandı, 112 ekibi ile acil servise getirildi.'),
    (20, '71628880330', 'İç Hastalıkları', 'Diyet yapmadan kilo kaybediyorum', 'Orta', 45, 'Ciddi', 'Değerlendirme gerektiren belirti: İsteksiz kilo kaybı.', 'Kapatıldı', 'Hasta başvurusunu geri çekti.');

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM public.sikayet_basvurulari r JOIN public.hastalar p USING (patient_id)
               JOIN s_request s ON s.national_id = p.national_id) THEN
        RAISE EXCEPTION 'Örnek başvurular daha önce eklenmiş, işlem yapılmadı.';
    END IF;
END $$;

-- Yönlendirilen başvurular hastanın örnek randevusuna bağlanır.
INSERT INTO public.sikayet_basvurulari (patient_id, suggested_department_id, appointment_id, resolved_by, complaint, severity,
                                    duration_days, urgency, evaluation, status, resolution_note, created_at, resolved_at)
SELECT p.patient_id, d.department_id,
       CASE WHEN s.status = 'Yönlendirildi' THEN
           (SELECT max(a.appointment_id) FROM public.randevular a WHERE a.patient_id = p.patient_id) END,
       CASE WHEN s.status <> 'Bekliyor' THEN
           (SELECT u.user_id FROM public.kullanicilar u WHERE u.username = 'danisma.zehra') END,
       s.complaint, s.severity, s.days, s.urgency, s.evaluation, s.status, s.note,
       v.created_at, CASE WHEN s.status <> 'Bekliyor' THEN v.created_at + make_interval(mins => 15 + s.no * 3) END
FROM s_request s
CROSS JOIN LATERAL (SELECT public.fn_hospital_now() - make_interval(hours => s.no * 3, mins => s.no * 17 % 60) AS created_at) v
JOIN public.hastalar p ON p.national_id = s.national_id
LEFT JOIN public.bolumler d ON d.department_name = s.department
ORDER BY s.no DESC;
