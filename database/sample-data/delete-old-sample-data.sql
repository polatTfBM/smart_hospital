-- İlk sürümdeki örnek kayıtları siler: 'ornek.*' hesapları, 0999000 ile başlayan hastalar ve bunlara bağlı her şey.
-- load-sample-data.sh --replace-old ile, yenilerinin eklendiği aynı işlem içinde çalışır.
-- Yönetici, kullanıcının açtığı hastalar ve onların randevuları korunur. Bölüm, tanı, ilaç ve tetkik listeleri silinmez.
CREATE TEMP TABLE old_patient ON COMMIT DROP AS
SELECT patient_id FROM public.hastalar WHERE national_id LIKE '0999000%';
CREATE TEMP TABLE old_doctor ON COMMIT DROP AS
SELECT d.doctor_id, d.user_id, u.username FROM public.doktorlar d JOIN public.kullanicilar u USING (user_id)
WHERE u.username ~ '^ornek\.doktor[0-9]{2}$';

DELETE FROM public.sikayet_basvurulari WHERE patient_id IN (SELECT patient_id FROM old_patient);
-- Reçete kalemleri, ilaç kullanım kayıtları, tanı bağları ve tetkik sonuçları basamaklı silinir.
DELETE FROM public.receteler WHERE patient_id IN (SELECT patient_id FROM old_patient);
DELETE FROM public.muayene_kayitlari WHERE patient_id IN (SELECT patient_id FROM old_patient);
DELETE FROM public.randevular WHERE patient_id IN (SELECT patient_id FROM old_patient);
DELETE FROM public.hastalar WHERE patient_id IN (SELECT patient_id FROM old_patient);

-- Kullanıcının kendi kaydı bağlı olan doktor silinemez; satırı yeni kişinin bilgileriyle güncellenir, randevu aynen kalır.
CREATE TEMP TABLE kept_doctor ON COMMIT DROP AS
SELECT o.* FROM old_doctor o
WHERE EXISTS (SELECT 1 FROM public.randevular a WHERE a.doctor_id = o.doctor_id)
   OR EXISTS (SELECT 1 FROM public.muayene_kayitlari m WHERE m.doctor_id = o.doctor_id)
   OR EXISTS (SELECT 1 FROM public.receteler p WHERE p.doctor_id = o.doctor_id);

CREATE TEMP TABLE new_doctor (old_username text, username text, first_name text, last_name text, specialization text,
                              phone text) ON COMMIT DROP;
INSERT INTO new_doctor VALUES
    ('ornek.doktor01', 'dr.elif.aksoy', 'Elif', 'Aksoy', 'Aile Hekimliği Uzmanı', '0500 480 42 19'),
    ('ornek.doktor02', 'dr.murat.cetin', 'Murat', 'Çetin', 'Aile Hekimliği Uzmanı', '0500 656 70 29'),
    ('ornek.doktor03', 'dr.hulya.erdem', 'Hülya', 'Erdem', 'İç Hastalıkları Uzmanı', '0500 497 80 15'),
    ('ornek.doktor04', 'dr.serdar.polatli', 'Serdar', 'Polatlı', 'İç Hastalıkları Uzmanı', '0500 755 64 39'),
    ('ornek.doktor05', 'dr.levent.karaca', 'Levent', 'Karaca', 'Kardiyoloji Uzmanı', '0500 941 51 49'),
    ('ornek.doktor06', 'dr.gokce.tuncer', 'Gökçe', 'Tuncer', 'Girişimsel Kardiyoloji', '0500 306 29 89'),
    ('ornek.doktor07', 'dr.bulent.sari', 'Bülent', 'Sarı', 'Nöroloji Uzmanı', '0500 474 99 46'),
    ('ornek.doktor08', 'dr.esra.kocak', 'Esra', 'Koçak', 'Göz Hastalıkları Uzmanı', '0500 278 83 39'),
    ('ornek.doktor09', 'dr.onur.yalcin', 'Onur', 'Yalçın', 'Kulak Burun Boğaz Uzmanı', '0500 832 43 57'),
    ('ornek.doktor10', 'dr.seda.guler', 'Seda', 'Güler', 'Dermatoloji Uzmanı', '0500 526 67 69'),
    ('ornek.doktor11', 'dr.tarik.bozkurt', 'Tarık', 'Bozkurt', 'Ortopedi ve Travmatoloji Uzmanı', '0500 246 43 25'),
    ('ornek.doktor12', 'dr.asli.duman', 'Aslı', 'Duman', 'Fizik Tedavi Uzmanı', '0500 969 13 78'),
    ('ornek.doktor13', 'dr.haluk.ozer', 'Haluk', 'Özer', 'Üroloji Uzmanı', '0500 795 83 23'),
    ('ornek.doktor14', 'dr.zeliha.acar', 'Zeliha', 'Acar', 'Kadın Hastalıkları ve Doğum Uzmanı', '0500 687 37 26'),
    ('ornek.doktor15', 'dr.berk.simsek', 'Berk', 'Şimşek', 'Çocuk Hastalıkları Uzmanı', '0500 265 66 48'),
    ('ornek.doktor16', 'dr.nurcan.bayram', 'Nurcan', 'Bayram', 'Psikiyatri Uzmanı', '0500 958 87 12'),
    ('ornek.doktor17', 'dr.kemal.ucar', 'Kemal', 'Uçar', 'Gastroenteroloji Uzmanı', '0500 421 21 16'),
    ('ornek.doktor18', 'dr.sibel.korkmaz', 'Sibel', 'Korkmaz', 'Göğüs Hastalıkları Uzmanı', '0500 800 35 99'),
    ('ornek.doktor19', 'dr.ferhat.aslan', 'Ferhat', 'Aslan', 'Endokrinoloji Uzmanı', '0500 907 75 70'),
    ('ornek.doktor20', 'dr.meltem.isik', 'Meltem', 'Işık', 'Genel Cerrahi Uzmanı', '0500 850 89 17'),
    ('ornek.doktor21', 'dr.cihan.turan', 'Cihan', 'Turan', 'Enfeksiyon Hastalıkları Uzmanı', '0500 503 25 50'),
    ('ornek.doktor22', 'dr.ozlem.kurt', 'Özlem', 'Kurt', 'Nefroloji Uzmanı', '0500 752 11 81'),
    ('ornek.doktor23', 'dr.tamer.dogan', 'Tamer', 'Doğan', 'Romatoloji Uzmanı', '0500 563 72 48'),
    ('ornek.doktor24', 'dr.gamze.tekin', 'Gamze', 'Tekin', 'Diş Hekimi', '0500 359 82 34');

UPDATE public.doktorlar d SET first_name = n.first_name, last_name = n.last_name, specialization = n.specialization, phone = n.phone
FROM kept_doctor k JOIN new_doctor n ON n.old_username = k.username
WHERE d.doctor_id = k.doctor_id;
UPDATE public.kullanicilar u SET username = n.username, email = substr(n.username, 4) || '@smarthospital.example.com',
                          password_hash = current_setting('app.doctor_hash')
FROM kept_doctor k JOIN new_doctor n ON n.old_username = k.username
WHERE u.user_id = k.user_id;

DELETE FROM public.doktorlar WHERE doctor_id IN (SELECT doctor_id FROM old_doctor)
                             AND doctor_id NOT IN (SELECT doctor_id FROM kept_doctor);
DELETE FROM public.kullanicilar WHERE username ~ '^ornek\.(doktor|danisma|hasta)[0-9]{2}$';
