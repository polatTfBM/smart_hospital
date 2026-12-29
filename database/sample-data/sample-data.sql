-- Smart Hospital: gerçekçi ama uydurma örnek veriler (16 tabloya en az 20'şer kayıt).
-- Şikâyet başvuruları sample-triage-requests.sql dosyasındadır.
-- Çalıştırma: sh database/sample-data/load-sample-data.sh
--
-- * Bütün kişiler, adresler ve sonuçlar uydurmadır. Kimlik numaralarının doğrulama hanesi bilerek yanlıştır,
--   0500 ile başlayan telefonlar ve example.com adresleri kullanımda değildir; gerçek kişiye denk gelmez.
-- * Örnek hesaplar e-posta adresinden tanınır: '...@example.com' ve '...@smarthospital.example.com'.
-- * Var olan satırları silmez. İkinci kez çalıştırılırsa hiçbir şey eklemeden durur.
-- * roller, randevu_durumlari ve randevu_oncelikleri sabit listelerdir; buraya satır eklenmez.
-- * Parolalar bu dosyada yoktur; betik BCrypt özetlerini app.*_hash ayarlarıyla verir.

DO $$
DECLARE
    v_name text;
BEGIN
    FOREACH v_name IN ARRAY ARRAY['app.doctor_hash', 'app.reception_hash', 'app.patient_hash'] LOOP
        IF coalesce(current_setting(v_name, true), '') !~ '^\$2[aby]\$[0-9]{2}\$.{53}$' THEN
            RAISE EXCEPTION 'Parola özeti verilmedi. load-sample-data.sh betiğini kullanın.';
        END IF;
    END LOOP;
    IF EXISTS (SELECT 1 FROM public.kullanicilar WHERE username = 'zeynep.arslan') THEN
        RAISE EXCEPTION 'Örnek veriler daha önce eklenmiş, işlem yapılmadı.';
    END IF;
END $$;

-- ---------------------------------------------------------------- Bölümler
INSERT INTO public.bolumler (department_name, description) VALUES
    ('Aile Hekimliği', 'Genel sağlık kontrolü ve sık görülen hafif hastalıklar'),
    ('İç Hastalıkları', 'Tansiyon, halsizlik ve iç organ hastalıkları'),
    ('Kardiyoloji', 'Kalp ve damar hastalıkları'),
    ('Nöroloji', 'Baş ağrısı, baş dönmesi ve sinir sistemi hastalıkları'),
    ('Göz Hastalıkları', 'Görme bozuklukları ve göz hastalıkları'),
    ('Kulak Burun Boğaz', 'Kulak, burun, sinüs ve boğaz hastalıkları'),
    ('Dermatoloji', 'Cilt, saç ve tırnak hastalıkları'),
    ('Ortopedi ve Travmatoloji', 'Kemik, eklem ve yaralanmalar'),
    ('Fizik Tedavi ve Rehabilitasyon', 'Kas ve omurga ağrıları, hareket kısıtlılığı'),
    ('Üroloji', 'İdrar yolları ve prostat hastalıkları'),
    ('Kadın Hastalıkları ve Doğum', 'Kadın sağlığı, gebelik ve doğum'),
    ('Çocuk Sağlığı ve Hastalıkları', '18 yaş altı hastaların muayenesi'),
    ('Psikiyatri', 'Kaygı, uyku ve duygu durum sorunları'),
    ('Gastroenteroloji', 'Mide, bağırsak ve karaciğer hastalıkları'),
    ('Göğüs Hastalıkları', 'Akciğer ve solunum yolu hastalıkları'),
    ('Endokrinoloji', 'Şeker, tiroit ve hormon hastalıkları'),
    ('Genel Cerrahi', 'Fıtık, safra kesesi ve cerrahi hastalıklar'),
    ('Enfeksiyon Hastalıkları', 'Bulaşıcı hastalıklar ve ateşli hastalıklar'),
    ('Nefroloji', 'Böbrek hastalıkları'),
    ('Romatoloji', 'Eklem ve bağ dokusu iltihapları'),
    ('Ağız ve Diş Sağlığı', 'Diş ve diş eti hastalıkları')
ON CONFLICT (department_name) DO NOTHING;

-- ---------------------------------------------------------------- Tanılar
INSERT INTO public.tanilar (diagnosis_code, diagnosis_name, description) VALUES
    ('J00', 'Akut nazofarenjit (soğuk algınlığı)', 'Üst solunum yolunun hafif viral enfeksiyonu'),
    ('J30', 'Alerjik rinit', 'Alerjiye bağlı burun akıntısı ve hapşırma'),
    ('J01', 'Akut sinüzit', 'Sinüslerin iltihaplanması'),
    ('J02', 'Akut farenjit', 'Boğaz iltihabı'),
    ('J20', 'Akut bronşit', 'Bronşların iltihaplanması'),
    ('J45', 'Astım', 'Hava yollarının kronik daralması'),
    ('I10', 'Esansiyel hipertansiyon', 'Nedeni belirli olmayan yüksek tansiyon'),
    ('I49', 'Kalp ritim bozukluğu', 'Kalp atım düzeninde bozulma'),
    ('E11', 'Tip 2 diyabet', 'Kan şekerinin kronik yüksekliği'),
    ('E03', 'Hipotiroidi', 'Tiroit bezinin az çalışması'),
    ('K21', 'Gastroözofageal reflü', 'Mide asidinin yemek borusuna kaçması'),
    ('K29', 'Gastrit', 'Mide zarının iltihaplanması'),
    ('G43', 'Migren', 'Ataklar hâlinde gelen baş ağrısı'),
    ('G44', 'Gerilim tipi baş ağrısı', 'Kas gerginliğine bağlı baş ağrısı'),
    ('M54', 'Bel ağrısı', 'Bel bölgesinde mekanik ağrı'),
    ('M17', 'Diz kireçlenmesi', 'Diz ekleminde aşınma'),
    ('S93', 'Ayak bileği burkulması', 'Ayak bileği bağlarında zorlanma'),
    ('L20', 'Atopik dermatit', 'Kaşıntılı cilt iltihabı'),
    ('L70', 'Akne', 'Sivilce'),
    ('H10', 'Konjonktivit', 'Göz zarının iltihaplanması'),
    ('H52', 'Kırma kusuru', 'Miyop, hipermetrop veya astigmat'),
    ('N30', 'Sistit', 'İdrar kesesi iltihabı'),
    ('F41', 'Anksiyete bozukluğu', 'Sürekli kaygı ve gerginlik'),
    ('K02', 'Diş çürüğü', 'Diş dokusunun bakteriyle bozulması'),
    ('A09', 'Akut gastroenterit', 'İshal ve kusmayla giden bağırsak enfeksiyonu'),
    ('D50', 'Demir eksikliği anemisi', 'Demir eksikliğine bağlı kansızlık')
ON CONFLICT (diagnosis_code) DO NOTHING;

-- ---------------------------------------------------------------- İlaçlar (ticari ad kullanılmaz)
INSERT INTO public.ilaclar (medication_name, active_ingredient, dosage_form, description) VALUES
    ('Parasetamol 500 mg', 'Parasetamol', 'Tablet', 'Ağrı kesici ve ateş düşürücü'),
    ('İbuprofen 400 mg', 'İbuprofen', 'Tablet', 'Ağrı kesici ve iltihap giderici'),
    ('Setirizin 10 mg', 'Setirizin', 'Tablet', 'Alerji ilacı'),
    ('Amoksisilin 500 mg', 'Amoksisilin', 'Kapsül', 'Antibiyotik'),
    ('Serum fizyolojik burun spreyi', 'Sodyum klorür', 'Sprey', 'Burun temizliği'),
    ('Salbutamol inhaler', 'Salbutamol', 'İnhaler', 'Bronş genişletici'),
    ('Amlodipin 5 mg', 'Amlodipin', 'Tablet', 'Tansiyon ilacı'),
    ('Metoprolol 50 mg', 'Metoprolol', 'Tablet', 'Ritim ve tansiyon ilacı'),
    ('Metformin 850 mg', 'Metformin', 'Tablet', 'Şeker ilacı'),
    ('Levotiroksin 50 mcg', 'Levotiroksin', 'Tablet', 'Tiroit hormonu'),
    ('Pantoprazol 40 mg', 'Pantoprazol', 'Tablet', 'Mide koruyucu'),
    ('Antiasit süspansiyon', 'Sodyum aljinat', 'Şurup', 'Mide asidini azaltır'),
    ('Sumatriptan 50 mg', 'Sumatriptan', 'Tablet', 'Migren atağı ilacı'),
    ('Tizanidin 2 mg', 'Tizanidin', 'Tablet', 'Kas gevşetici'),
    ('Diklofenak jel', 'Diklofenak', 'Jel', 'Bölgesel ağrı kesici'),
    ('Hidrokortizon krem', 'Hidrokortizon', 'Krem', 'Cilt iltihabını azaltır'),
    ('Benzoil peroksit jel', 'Benzoil peroksit', 'Jel', 'Akne tedavisi'),
    ('Yapay gözyaşı damlası', 'Karboksimetilselüloz', 'Damla', 'Göz kuruluğunu giderir'),
    ('Tobramisin göz damlası', 'Tobramisin', 'Damla', 'Antibiyotikli göz damlası'),
    ('Fosfomisin 3 g', 'Fosfomisin', 'Saşe', 'İdrar yolu antibiyotiği'),
    ('Sertralin 50 mg', 'Sertralin', 'Tablet', 'Kaygı ve depresyon ilacı'),
    ('Klorheksidin gargara', 'Klorheksidin', 'Gargara', 'Ağız antiseptiği'),
    ('Ağızdan sıvı tuz karışımı', 'Glikoz ve elektrolit', 'Saşe', 'Sıvı kaybını karşılar'),
    ('Demir sülfat 80 mg', 'Demir sülfat', 'Tablet', 'Demir desteği')
ON CONFLICT (medication_name) DO NOTHING;

-- ---------------------------------------------------------------- Tetkikler
INSERT INTO public.tetkikler (examination_name, examination_type, description) VALUES
    ('Tam kan sayımı', 'Laboratuvar', 'Kan hücrelerinin sayımı'),
    ('Açlık kan şekeri', 'Laboratuvar', 'En az 8 saat açlıkla ölçülen şeker'),
    ('HbA1c', 'Laboratuvar', 'Son üç ayın ortalama şekeri'),
    ('TSH', 'Laboratuvar', 'Tiroit uyarıcı hormon'),
    ('CRP', 'Laboratuvar', 'İltihap göstergesi'),
    ('Ferritin', 'Laboratuvar', 'Demir deposu'),
    ('Kreatinin', 'Laboratuvar', 'Böbrek işlevi'),
    ('ALT', 'Laboratuvar', 'Karaciğer işlevi'),
    ('Lipid profili', 'Laboratuvar', 'Kolesterol ve trigliserit'),
    ('Tam idrar tahlili', 'Laboratuvar', 'İdrarın genel incelemesi'),
    ('İdrar kültürü', 'Laboratuvar', 'İdrarda bakteri araştırması'),
    ('Boğaz kültürü', 'Laboratuvar', 'Boğazda bakteri araştırması'),
    ('Alerji testi', 'Laboratuvar', 'Alerjenlere duyarlılık'),
    ('Akciğer grafisi', 'Görüntüleme', 'Akciğer röntgeni'),
    ('Diz grafisi', 'Görüntüleme', 'Diz röntgeni'),
    ('Ayak bileği grafisi', 'Görüntüleme', 'Ayak bileği röntgeni'),
    ('Batın ultrasonografisi', 'Görüntüleme', 'Karın organlarının ultrasonu'),
    ('Bel MR', 'Görüntüleme', 'Bel omurlarının MR görüntüsü'),
    ('Beyin MR', 'Görüntüleme', 'Beynin MR görüntüsü'),
    ('Elektrokardiyografi', 'Kardiyoloji', 'Kalbin elektriksel kaydı'),
    ('Solunum fonksiyon testi', 'Fonksiyon testi', 'Akciğer kapasitesi'),
    ('Görme muayenesi', 'Fonksiyon testi', 'Görme keskinliği ve kırma kusuru'),
    ('Diş röntgeni', 'Görüntüleme', 'Dişlerin röntgeni'),
    ('Kan basıncı ölçümü', 'Fonksiyon testi', 'Tansiyon ölçümü')
ON CONFLICT (examination_name) DO NOTHING;

-- ---------------------------------------------------------------- Doktorlar
CREATE TEMP TABLE s_doctor (no int, first_name text, last_name text, department text, specialization text,
                            username text, phone text) ON COMMIT DROP;
INSERT INTO s_doctor VALUES
    (1, 'Elif', 'Aksoy', 'Aile Hekimliği', 'Aile Hekimliği Uzmanı', 'dr.elif.aksoy', '0500 480 42 19'),
    (2, 'Murat', 'Çetin', 'Aile Hekimliği', 'Aile Hekimliği Uzmanı', 'dr.murat.cetin', '0500 656 70 29'),
    (3, 'Hülya', 'Erdem', 'İç Hastalıkları', 'İç Hastalıkları Uzmanı', 'dr.hulya.erdem', '0500 497 80 15'),
    (4, 'Serdar', 'Polatlı', 'İç Hastalıkları', 'İç Hastalıkları Uzmanı', 'dr.serdar.polatli', '0500 755 64 39'),
    (5, 'Levent', 'Karaca', 'Kardiyoloji', 'Kardiyoloji Uzmanı', 'dr.levent.karaca', '0500 941 51 49'),
    (6, 'Gökçe', 'Tuncer', 'Kardiyoloji', 'Girişimsel Kardiyoloji', 'dr.gokce.tuncer', '0500 306 29 89'),
    (7, 'Bülent', 'Sarı', 'Nöroloji', 'Nöroloji Uzmanı', 'dr.bulent.sari', '0500 474 99 46'),
    (8, 'Esra', 'Koçak', 'Göz Hastalıkları', 'Göz Hastalıkları Uzmanı', 'dr.esra.kocak', '0500 278 83 39'),
    (9, 'Onur', 'Yalçın', 'Kulak Burun Boğaz', 'Kulak Burun Boğaz Uzmanı', 'dr.onur.yalcin', '0500 832 43 57'),
    (10, 'Seda', 'Güler', 'Dermatoloji', 'Dermatoloji Uzmanı', 'dr.seda.guler', '0500 526 67 69'),
    (11, 'Tarık', 'Bozkurt', 'Ortopedi ve Travmatoloji', 'Ortopedi ve Travmatoloji Uzmanı', 'dr.tarik.bozkurt', '0500 246 43 25'),
    (12, 'Aslı', 'Duman', 'Fizik Tedavi ve Rehabilitasyon', 'Fizik Tedavi Uzmanı', 'dr.asli.duman', '0500 969 13 78'),
    (13, 'Haluk', 'Özer', 'Üroloji', 'Üroloji Uzmanı', 'dr.haluk.ozer', '0500 795 83 23'),
    (14, 'Zeliha', 'Acar', 'Kadın Hastalıkları ve Doğum', 'Kadın Hastalıkları ve Doğum Uzmanı', 'dr.zeliha.acar', '0500 687 37 26'),
    (15, 'Berk', 'Şimşek', 'Çocuk Sağlığı ve Hastalıkları', 'Çocuk Hastalıkları Uzmanı', 'dr.berk.simsek', '0500 265 66 48'),
    (16, 'Nurcan', 'Bayram', 'Psikiyatri', 'Psikiyatri Uzmanı', 'dr.nurcan.bayram', '0500 958 87 12'),
    (17, 'Kemal', 'Uçar', 'Gastroenteroloji', 'Gastroenteroloji Uzmanı', 'dr.kemal.ucar', '0500 421 21 16'),
    (18, 'Sibel', 'Korkmaz', 'Göğüs Hastalıkları', 'Göğüs Hastalıkları Uzmanı', 'dr.sibel.korkmaz', '0500 800 35 99'),
    (19, 'Ferhat', 'Aslan', 'Endokrinoloji', 'Endokrinoloji Uzmanı', 'dr.ferhat.aslan', '0500 907 75 70'),
    (20, 'Meltem', 'Işık', 'Genel Cerrahi', 'Genel Cerrahi Uzmanı', 'dr.meltem.isik', '0500 850 89 17'),
    (21, 'Cihan', 'Turan', 'Enfeksiyon Hastalıkları', 'Enfeksiyon Hastalıkları Uzmanı', 'dr.cihan.turan', '0500 503 25 50'),
    (22, 'Özlem', 'Kurt', 'Nefroloji', 'Nefroloji Uzmanı', 'dr.ozlem.kurt', '0500 752 11 81'),
    (23, 'Tamer', 'Doğan', 'Romatoloji', 'Romatoloji Uzmanı', 'dr.tamer.dogan', '0500 563 72 48'),
    (24, 'Gamze', 'Tekin', 'Ağız ve Diş Sağlığı', 'Diş Hekimi', 'dr.gamze.tekin', '0500 359 82 34');

-- Kullanıcı kaydı bağlı olduğu için silinmeyen doktorun hesabı önceden bulunabilir; o satır yeniden eklenmez.
INSERT INTO public.kullanicilar (username, password_hash, email, created_at)
SELECT username, current_setting('app.doctor_hash'), substr(username, 4) || '@smarthospital.example.com',
       public.fn_hospital_now() - interval '180 days'
FROM s_doctor ORDER BY no
ON CONFLICT (username) DO NOTHING;

INSERT INTO public.doktorlar (department_id, user_id, first_name, last_name, specialization, phone)
SELECT d.department_id, u.user_id, s.first_name, s.last_name, s.specialization, s.phone
FROM s_doctor s
JOIN public.bolumler d ON d.department_name = s.department
JOIN public.kullanicilar u ON u.username = s.username
WHERE NOT EXISTS (SELECT 1 FROM public.doktorlar x WHERE x.user_id = u.user_id)
ORDER BY s.no;

-- ---------------------------------------------------------------- Danışma görevlileri
CREATE TEMP TABLE s_reception (no int, username text, mailbox text) ON COMMIT DROP;
INSERT INTO s_reception VALUES
    (1, 'danisma.zehra', 'zehra.kilic'),
    (2, 'danisma.emine', 'emine.yavuz'),
    (3, 'danisma.ugur', 'ugur.demirci'),
    (4, 'danisma.filiz', 'filiz.ates');

INSERT INTO public.kullanicilar (username, password_hash, email, created_at)
SELECT username, current_setting('app.reception_hash'), mailbox || '@smarthospital.example.com',
       public.fn_hospital_now() - interval '180 days'
FROM s_reception ORDER BY no;

-- ---------------------------------------------------------------- Hastalar
CREATE TEMP TABLE s_patient (no int, national_id text, first_name text, last_name text, birth_date date, gender text,
                             phone text, address text, username text) ON COMMIT DROP;
INSERT INTO s_patient VALUES
    (1, '21982901405', 'Zeynep', 'Arslan', '1991-03-12', 'Kadın', '0500 580 96 84', 'Bahçelievler Mah. 42. Sok. No: 7/5, Çankaya/Ankara', 'zeynep.arslan'),
    (2, '43954993572', 'Mustafa', 'Yıldız', '1974-07-25', 'Erkek', '0500 487 65 79', 'Etlik Mah. Halil Sezai Cad. No: 31/8, Keçiören/Ankara', 'mustafa.yildiz'),
    (3, '96047395385', 'Büşra', 'Şahin', '2001-11-02', 'Kadın', '0500 963 16 52', 'Kızılırmak Mah. 1443. Sok. No: 12/21, Çankaya/Ankara', 'busra.sahin'),
    (4, '74017307897', 'Hasan', 'Öztürk', '1961-01-19', 'Erkek', '0500 564 59 45', 'Demetevler Mah. 9. Cad. No: 18/3, Yenimahalle/Ankara', 'hasan.ozturk'),
    (5, '42461061822', 'Fatma', 'Kaplan', '1968-05-30', 'Kadın', '0500 298 94 81', 'Şirinevler Mah. Aksaray Cad. No: 44/2, Altındağ/Ankara', 'fatma.kaplan'),
    (6, '60553511112', 'Emirhan', 'Aydın', '1997-09-14', 'Erkek', '0500 543 39 79', 'Emek Mah. 8. Cad. No: 63/10, Çankaya/Ankara', 'emirhan.aydin'),
    (7, '59137636847', 'Hatice', 'Çelik', '1956-12-08', 'Kadın', '0500 328 70 11', 'Batıkent Mah. Kardelen Sok. No: 5/14, Yenimahalle/Ankara', 'hatice.celik'),
    (8, '95026479595', 'İbrahim', 'Koç', '1959-02-21', 'Erkek', '0500 602 16 62', 'Piyade Mah. İstasyon Cad. No: 27/6, Etimesgut/Ankara', 'ibrahim.koc'),
    (9, '20440257040', 'Sevgi', 'Kara', '1973-06-17', 'Kadın', '0500 252 32 25', 'Eryaman Mah. 270. Cad. No: 9/33, Etimesgut/Ankara', 'sevgi.kara'),
    (10, '73117213039', 'Tuğba', 'Özdemir', '1988-10-05', 'Kadın', '0500 609 18 16', 'Fatih Mah. Lale Sok. No: 16/4, Sincan/Ankara', 'tugba.ozdemir'),
    (11, '36642442780', 'Merve', 'Aydoğan', '1990-04-28', 'Kadın', '0500 734 35 98', 'Ayrancı Mah. Güvenlik Cad. No: 71/9, Çankaya/Ankara', 'merve.aydogan'),
    (12, '92398863555', 'Derya', 'Şen', '1995-08-11', 'Kadın', '0500 663 90 23', 'Kavacık Mah. Pınar Sok. No: 22/7, Keçiören/Ankara', 'derya.sen'),
    (13, '76683199562', 'Selim', 'Yılmaz', '1981-03-03', 'Erkek', '0500 881 69 12', 'Abidinpaşa Mah. Tıp Fakültesi Cad. No: 104/11, Mamak/Ankara', 'selim.yilmaz'),
    (14, '39855082576', 'Ayşenur', 'Polat', '2002-07-07', 'Kadın', '0500 268 14 24', 'Beşevler Mah. 11. Sok. No: 3/2, Çankaya/Ankara', 'aysenur.polat'),
    (15, '13728847559', 'Recep', 'Güneş', '1955-09-29', 'Erkek', '0500 921 52 48', 'Aydınlıkevler Mah. İrfan Baştuğ Cad. No: 58/1, Altındağ/Ankara', 'recep.gunes'),
    (16, '31798290385', 'Gizem', 'Kılınç', '1997-01-15', 'Kadın', '0500 468 96 37', 'Ümitköy Mah. 2432. Cad. No: 14/18, Çankaya/Ankara', 'gizem.kilinc'),
    (17, '31304977640', 'Ali Eymen', 'Bulut', '2018-05-20', 'Erkek', '0500 813 18 60', 'Yaşamkent Mah. 3222. Sok. No: 6/12, Çankaya/Ankara', 'ali.eymen.bulut'),
    (18, '98089406242', 'Beyza', 'Avcı', '2005-02-10', 'Kadın', '0500 608 46 85', 'Dikimevi Mah. Cemal Gürsel Cad. No: 39/5, Mamak/Ankara', 'beyza.avci'),
    (19, '11061807713', 'Yusuf', 'Taş', '2003-12-24', 'Erkek', '0500 833 51 23', 'Gazi Mah. Silahtar Cad. No: 81/16, Yenimahalle/Ankara', 'yusuf.tas'),
    (20, '99541856969', 'Nurgül', 'Ünal', '1986-06-06', 'Kadın', '0500 675 45 66', 'Karşıyaka Mah. Barış Sok. No: 19/3, Gölbaşı/Ankara', 'nurgul.unal'),
    (21, '28463463594', 'Hüseyin', 'Aktaş', '1979-10-18', 'Erkek', '0500 827 97 58', 'İncek Mah. Turgut Özal Bul. No: 120/24, Gölbaşı/Ankara', 'huseyin.aktas'),
    (22, '79897270895', 'Pınar', 'Keskin', '1992-08-22', 'Kadın', '0500 726 82 48', 'Oran Mah. Zülfü Tiğrel Cad. No: 8/15, Çankaya/Ankara', 'pinar.keskin'),
    (23, '68787818295', 'Osman', 'Erdoğdu', '1970-04-09', 'Erkek', '0500 772 69 51', 'Hasköy Mah. Plevne Cad. No: 47/4, Altındağ/Ankara', 'osman.erdogdu'),
    (24, '74344456430', 'Gülşah', 'Toprak', '1983-11-27', 'Kadın', '0500 543 86 86', 'Şentepe Mah. Vatan Cad. No: 55/8, Yenimahalle/Ankara', 'gulsah.toprak'),
    (25, '69605935072', 'Ramazan', 'Çakır', '1965-03-31', 'Erkek', '0500 483 67 44', 'Pursaklar Merkez Mah. Atatürk Cad. No: 26/7, Pursaklar/Ankara', 'ramazan.cakir'),
    (26, '18547427713', 'Sinem', 'Uysal', '1994-12-13', 'Kadın', '0500 362 90 48', 'Kurtuluş Mah. Cemal Gürsel Cad. No: 90/6, Çankaya/Ankara', 'sinem.uysal'),
    (27, '58126817992', 'Eylül Naz', 'Sönmez', '2015-09-03', 'Kadın', '0500 214 45 94', 'Elvankent Mah. Yunus Emre Cad. No: 33/20, Etimesgut/Ankara', 'eylul.naz.sonmez'),
    (28, '21154357777', 'Burak', 'Altun', '1989-05-08', 'Erkek', '0500 465 14 67', 'Balgat Mah. 1420. Sok. No: 11/13, Çankaya/Ankara', 'burak.altun'),
    (29, '46848977343', 'Şerife', 'Gündoğdu', '1950-08-16', 'Kadın', '0500 818 19 18', 'Tuzluçayır Mah. Tıp Sok. No: 2/1, Mamak/Ankara', 'serife.gundogdu'),
    (30, '71628880330', 'Kadir', 'Ergün', '1977-02-02', 'Erkek', '0500 857 90 59', 'Törekent Mah. 1972. Cad. No: 65/9, Sincan/Ankara', 'kadir.ergun');

INSERT INTO public.kullanicilar (username, password_hash, email, created_at)
SELECT username, current_setting('app.patient_hash'), username || '@example.com',
       public.fn_hospital_now() - make_interval(days => 100 + no)
FROM s_patient ORDER BY no;

INSERT INTO public.hastalar (national_id, first_name, last_name, birth_date, gender, phone, email, address, user_id, created_at)
SELECT s.national_id, s.first_name, s.last_name, s.birth_date, s.gender, s.phone, u.email, s.address, u.user_id, u.created_at
FROM s_patient s
JOIN public.kullanicilar u ON u.username = s.username
ORDER BY s.no;

INSERT INTO public.kullanici_rolleri (user_id, role_id)
SELECT u.user_id, r.role_id
FROM (SELECT username, 'DOCTOR' role_name FROM s_doctor
      UNION ALL SELECT username, 'RECEPTIONIST' FROM s_reception
      UNION ALL SELECT username, 'PATIENT' FROM s_patient) s
JOIN public.kullanicilar u ON u.username = s.username
JOIN public.roller r ON r.role_name = s.role_name
ON CONFLICT DO NOTHING;

-- ---------------------------------------------------------------- Çalışma saatleri: yarından başlayarak 8 hafta, hafta içi
INSERT INTO public.doktor_calisma_saatleri (doctor_id, work_date, start_time, end_time, is_available)
SELECT d.doctor_id, day::date, shift.start_time, shift.end_time, true
FROM s_doctor s
JOIN public.kullanicilar u ON u.username = s.username
JOIN public.doktorlar d ON d.user_id = u.user_id
CROSS JOIN generate_series(public.fn_hospital_now()::date + 1, public.fn_hospital_now()::date + 56, interval '1 day') day
CROSS JOIN LATERAL (VALUES
    (CASE WHEN s.no % 2 = 0 THEN time '09:00' ELSE time '13:00' END,
     CASE WHEN s.no % 2 = 0 THEN time '12:00' ELSE time '17:00' END)) shift(start_time, end_time)
WHERE extract(isodow FROM day) < 6
  AND to_char(day, 'MM-DD') NOT IN ('01-01', '04-23', '05-01', '05-19', '07-15', '08-30', '10-29')
  AND NOT EXISTS (SELECT 1 FROM public.doktor_calisma_saatleri x WHERE x.doctor_id = d.doctor_id)
ORDER BY d.doctor_id, day;

-- ---------------------------------------------------------------- Geçmiş muayeneler
CREATE TEMP TABLE s_case (
    no int, patient_no int, doctor_no int, days_ago int, code text, symptoms text, exam_notes text, follow_up boolean,
    medication text, dosage text, frequency text, days int, instructions text,
    examination text, result_value text, result_notes text, diagnosis_notes text) ON COMMIT DROP;
INSERT INTO s_case VALUES
    (1, 1, 1, 12, 'J00', 'Üç gündür burun akıntısı, hapşırma ve hafif boğaz ağrısı', 'Boğaz hafif kızarık, akciğer sesleri doğal', False, 'Parasetamol 500 mg', '500 mg', 'Günde 3', 5, 'Tok karnına alın', 'CRP', '3 mg/L', 'Normal sınırlarda', 'Viral enfeksiyon, dinlenme ve bol sıvı önerildi'),
    (2, 1, 3, 95, 'D50', 'Çabuk yorulma, saç dökülmesi', 'Konjonktivalar soluk', True, 'Demir sülfat 80 mg', '80 mg', 'Günde 1', 60, 'Çay ve kahveyle birlikte almayın', 'Ferritin', '8 ng/mL', 'Düşük', 'Demir desteği başlandı'),
    (3, 2, 5, 34, 'I10', 'Ense ağrısı, evde ölçülen tansiyon yüksek', 'İki koldan ölçümde tansiyon yüksek, kalp sesleri doğal', True, 'Amlodipin 5 mg', '5 mg', 'Günde 1', 30, 'Her sabah aynı saatte alın', 'Kan basıncı ölçümü', '155/95 mmHg', 'Yüksek', 'Tuz kısıtlaması ve evde tansiyon takibi önerildi'),
    (4, 2, 1, 6, 'I10', 'Tansiyon kontrolü, yakınması yok', 'Genel durum iyi, ödem yok', True, 'Amlodipin 5 mg', '5 mg', 'Günde 1', 30, 'Her sabah aynı saatte alın', 'Kan basıncı ölçümü', '132/84 mmHg', 'Tedaviye yanıt var', 'Aynı dozla devam'),
    (5, 3, 10, 27, 'L70', 'Yüzde ve sırtta altı aydır sivilce', 'Yüzde iltihaplı kabarıklıklar ve siyah noktalar', True, 'Benzoil peroksit jel', 'İnce tabaka', 'Günde 1', 60, 'Akşam temiz cilde sürün', 'Tam kan sayımı', 'Hemoglobin 13,4 g/dL', 'Normal', 'Orta şiddette akne'),
    (6, 4, 19, 41, 'E11', 'Çok su içme, sık idrara çıkma, ağız kuruluğu', 'Vücut kitle indeksi 31, ayak nabızları alınıyor', True, 'Metformin 850 mg', '850 mg', 'Günde 2', 30, 'Yemekle birlikte alın', 'HbA1c', '%7,8', 'Yüksek', 'Yeni tanı, diyetisyene yönlendirildi'),
    (7, 4, 3, 9, 'E11', 'Diyabet kontrolü', 'İlaca bağlı yakınması yok, 3 kg kaybetmiş', True, 'Metformin 850 mg', '850 mg', 'Günde 2', 30, 'Yemekle birlikte alın', 'Açlık kan şekeri', '126 mg/dL', 'Hedefe yakın', 'Beslenme düzenine uyum iyi'),
    (8, 5, 23, 52, 'M17', 'Sağ dizde ağrı, merdiven çıkarken zorlanma', 'Diz hareketinde sürtünme hissi, şişlik yok', True, 'Diklofenak jel', 'İnce tabaka', 'Günde 2', 14, 'Açık yaraya sürmeyin', 'Diz grafisi', 'Eklem aralığında daralma', 'Evre 2 kireçlenme ile uyumlu', 'Kilo verme ve egzersiz önerildi'),
    (9, 6, 11, 18, 'S93', 'Halı sahada sol ayak bileği burkulması', 'Dış yan bağda hassasiyet, basabiliyor', False, 'İbuprofen 400 mg', '400 mg', 'Günde 2', 5, 'Tok karnına alın', 'Ayak bileği grafisi', 'Kırık saptanmadı', 'Yumuşak doku şişliği', 'Buz, bandaj ve istirahat önerildi'),
    (10, 7, 19, 63, 'E03', 'Halsizlik, üşüme ve kilo alma', 'Cilt kuru, tiroit bezi normal büyüklükte', True, 'Levotiroksin 50 mcg', '50 mcg', 'Günde 1', 30, 'Sabah aç karnına alın', 'TSH', '7,9 mIU/L', 'Yüksek', 'Altı hafta sonra TSH kontrolü'),
    (11, 8, 6, 47, 'I49', 'Dinlenirken gelen kısa süreli çarpıntı', 'Muayene sırasında nabız 76, ritim düzenli', True, 'Metoprolol 50 mg', '50 mg', 'Günde 1', 30, 'Doktora danışmadan bırakmayın', 'Elektrokardiyografi', 'Seyrek ek atım', 'Ritim takibi planlandı', 'Kafein azaltılması önerildi'),
    (12, 9, 17, 22, 'K21', 'Göğüste yanma, geceleri ağza ekşi su gelmesi', 'Karın muayenesi doğal', False, 'Pantoprazol 40 mg', '40 mg', 'Günde 1', 28, 'Kahvaltıdan yarım saat önce alın', 'Batın ultrasonografisi', 'Belirgin bulgu yok', 'Normal', 'Geç saatte yemek yenmemesi önerildi'),
    (13, 10, 9, 15, 'J01', 'On gündür yüzde dolgunluk ve geniz akıntısı', 'Yanak sinüslerinde hassasiyet', True, 'Amoksisilin 500 mg', '500 mg', 'Günde 3', 7, 'Kutuyu bitirin', 'Tam kan sayımı', 'Lökosit 10,8 bin/µL', 'Hafif yüksek', 'Penisilin alerjisi sorgulandı, yok'),
    (14, 11, 7, 38, 'G43', 'Ayda dört kez tek taraflı zonklayan baş ağrısı', 'Nörolojik muayene doğal', True, 'Sumatriptan 50 mg', '50 mg', 'Atakta 1', 10, 'Günde en çok 2 tablet', 'Beyin MR', 'Belirgin bulgu yok', 'Normal', 'Baş ağrısı günlüğü tutması istendi'),
    (15, 12, 13, 11, 'N30', 'İki gündür idrarda yanma ve sık idrara çıkma', 'Alt karında hafif hassasiyet, ateş yok', False, 'Fosfomisin 3 g', '3 g', 'Tek doz', 1, 'Akşam, mesane boşken alın', 'Tam idrar tahlili', 'Lökosit artmış', 'Enfeksiyonla uyumlu', 'Bol su içilmesi önerildi'),
    (16, 13, 12, 29, 'M54', 'Ağır kaldırma sonrası bel ağrısı', 'Bacağa yayılım yok, kas spazmı var', True, 'Tizanidin 2 mg', '2 mg', 'Günde 2', 7, 'Uyku yapabilir, araç kullanmayın', 'Bel MR', 'Hafif disk taşması', 'Sinir basısı yok', 'Fizik tedavi programı planlandı'),
    (17, 14, 8, 8, 'H10', 'Sağ gözde kızarıklık ve çapaklanma', 'Görme keskinliği tam, kornea saydam', False, 'Tobramisin göz damlası', '1 damla', 'Günde 4', 7, 'Lens kullanmayın', 'Görme muayenesi', 'Her iki göz 10/10', 'Normal', 'El hijyeni anlatıldı'),
    (18, 15, 18, 24, 'J20', 'İki haftadır balgamlı öksürük', 'İki akciğerde kaba sesler, oksijen %96', True, 'Salbutamol inhaler', '2 puf', 'Günde 3', 10, 'Kullanmadan önce çalkalayın', 'Akciğer grafisi', 'Bronş çizgilerinde artış', 'Zatürre bulgusu yok', 'Sigarayı bırakma desteği önerildi'),
    (19, 16, 16, 44, 'F41', 'Uykusuzluk, sınav döneminde artan gerginlik', 'Görüşme yapıldı, kendine zarar verme düşüncesi yok', True, 'Sertralin 50 mg', '50 mg', 'Günde 1', 30, 'Etkisi birkaç haftada başlar', 'TSH', '2,1 mIU/L', 'Normal', 'Dört hafta sonra kontrol'),
    (20, 17, 15, 13, 'J02', 'Boğaz ağrısı, iştahsızlık', 'Bademcikler kızarık, 19 kg', False, 'Parasetamol 500 mg', '250 mg', 'Günde 3', 3, 'Yarım tablet, tok karnına', 'Boğaz kültürü', 'Üreme olmadı', 'Viral enfeksiyonla uyumlu', 'Antibiyotik gerekmedi'),
    (21, 18, 24, 31, 'K02', 'Soğuk içecekte sağ alt dişte ağrı', 'Sağ alt azı dişinde çürük', True, 'Klorheksidin gargara', '15 ml', 'Günde 2', 7, 'Yutmayın', 'Diş röntgeni', 'Bir dişte derin çürük', 'Kök ucu sağlıklı', 'Dolgu planlandı'),
    (22, 19, 21, 10, 'A09', 'Dünden beri ishal, bulantı ve karın krampı', 'Sıvı kaybı hafif, karın yumuşak', False, 'Ağızdan sıvı tuz karışımı', '1 saşe', 'Her dışkılamadan sonra', 3, 'Bir bardak suda eritin', 'CRP', '9 mg/L', 'Hafif yüksek', 'Besin kaynaklı olduğu düşünüldü'),
    (23, 20, 14, 57, 'D50', 'Halsizlik, adet kanamalarında artış', 'Genel durum iyi, tansiyon 110/70', True, 'Demir sülfat 80 mg', '80 mg', 'Günde 1', 60, 'C vitamini içeren besinle alın', 'Tam kan sayımı', 'Hemoglobin 10,6 g/dL', 'Düşük', 'İki ay sonra kan sayımı tekrarı'),
    (24, 21, 4, 19, 'K29', 'Yemek sonrası mide ağrısı ve şişkinlik', 'Üst karında hafif hassasiyet', False, 'Antiasit süspansiyon', '10 ml', 'Günde 3', 10, 'Yemeklerden sonra alın', 'ALT', '24 U/L', 'Normal', 'Ağrı kesici kullanımının azaltılması önerildi'),
    (25, 22, 10, 36, 'L20', 'Dirsek içlerinde kaşıntı ve kuruluk', 'Kızarık, kuru plaklar', True, 'Hidrokortizon krem', 'İnce tabaka', 'Günde 2', 7, 'Yüze sürmeyin', 'Alerji testi', 'Ev tozu akarına duyarlılık', 'Pozitif', 'Nemlendirici kullanımı anlatıldı'),
    (26, 23, 18, 66, 'J45', 'Geceleri hırıltı ve kuru öksürük', 'Nefes verme süresi uzamış', True, 'Salbutamol inhaler', '2 puf', 'Gerektiğinde', 30, 'Yakınma olunca kullanın', 'Solunum fonksiyon testi', 'FEV1 %78', 'Hafif daralma', 'İnhaler kullanımı gösterildi'),
    (27, 24, 2, 72, 'J30', 'Hapşırma nöbetleri ve göz kaşıntısı', 'Burun mukozası soluk', False, 'Setirizin 10 mg', '10 mg', 'Günde 1', 20, 'Akşam alın', 'Alerji testi', 'Çayır polenine duyarlılık', 'Pozitif', 'Mevsimsel alerji'),
    (28, 25, 22, 33, 'I10', 'Ayaklarda hafif şişlik, tansiyon yüksekliği', 'Ayak bileklerinde hafif ödem', True, 'Amlodipin 5 mg', '5 mg', 'Günde 1', 30, 'Her sabah aynı saatte alın', 'Kreatinin', '1,3 mg/dL', 'Sınırda yüksek', 'Böbrek işlevi üç ayda bir izlenecek'),
    (29, 26, 7, 16, 'G44', 'Gün sonunda başta sıkışma hissi', 'Boyun kaslarında gerginlik', False, 'Parasetamol 500 mg', '500 mg', 'Gerektiğinde', 10, 'Günde en çok 3 tablet', 'Kan basıncı ölçümü', '118/76 mmHg', 'Normal', 'Ekran molası ve boyun egzersizi önerildi'),
    (30, 27, 15, 20, 'J00', 'Burun tıkanıklığı ve öksürük', 'Akciğer sesleri doğal, ateş 37,2', False, 'Serum fizyolojik burun spreyi', '1 sıkım', 'Günde 4', 7, 'Her iki burun deliğine', 'Tam kan sayımı', 'Lökosit 7,1 bin/µL', 'Normal', 'Okula ateşsiz dönebilir'),
    (31, 28, 8, 49, 'H52', 'Uzağı görmede zorluk, gözde yorulma', 'Göz dibi doğal', False, 'Yapay gözyaşı damlası', '1 damla', 'Günde 3', 30, 'Damlalığı göze değdirmeyin', 'Görme muayenesi', 'Sağ -1,25, sol -1,00', 'Miyop', 'Gözlük yazıldı'),
    (32, 29, 23, 26, 'M17', 'İki dizde sabah tutukluğu ve ağrı', 'Dizlerde hareket kısıtlılığı', True, 'Diklofenak jel', 'İnce tabaka', 'Günde 2', 14, 'Açık yaraya sürmeyin', 'Diz grafisi', 'İki dizde kireçlenme', 'Evre 3 ile uyumlu', 'Baston kullanımı ve fizik tedavi önerildi'),
    (33, 30, 17, 17, 'K21', 'Mide yanması, yemek sonrası geğirme', 'Karın muayenesi doğal', False, 'Pantoprazol 40 mg', '40 mg', 'Günde 1', 28, 'Kahvaltıdan yarım saat önce alın', 'Lipid profili', 'LDL 142 mg/dL', 'Sınırda yüksek', 'Yağlı besinlerin azaltılması önerildi');

-- Muayene anı: hafta sonuna denk gelen günler cumaya alınır.
CREATE TEMP TABLE s_record ON COMMIT DROP AS
SELECT c.no, p.patient_id, d.doctor_id, NULL::bigint AS record_id,
       (v.day - greatest(extract(isodow FROM v.day)::int - 5, 0)) + time '09:00' + make_interval(mins => (c.no % 14) * 30) AS examined_at
FROM s_case c
CROSS JOIN LATERAL (SELECT public.fn_hospital_now()::date - c.days_ago AS day) v
JOIN s_patient sp ON sp.no = c.patient_no
JOIN public.hastalar p ON p.national_id = sp.national_id
JOIN s_doctor sd ON sd.no = c.doctor_no
JOIN public.kullanicilar u ON u.username = sd.username
JOIN public.doktorlar d ON d.user_id = u.user_id;

-- Geçmişe randevu açılamadığı için bu muayeneler randevuya bağlı değildir.
INSERT INTO public.muayene_kayitlari (patient_id, doctor_id, examination_date, symptoms, examination_notes, follow_up_required)
SELECT r.patient_id, r.doctor_id, r.examined_at, c.symptoms, c.exam_notes, c.follow_up
FROM s_case c JOIN s_record r USING (no)
ORDER BY r.examined_at;

UPDATE s_record r SET record_id = m.record_id
FROM public.muayene_kayitlari m
WHERE m.patient_id = r.patient_id AND m.doctor_id = r.doctor_id AND m.examination_date = r.examined_at;

INSERT INTO public.muayene_tanilari (record_id, diagnosis_id, notes)
SELECT r.record_id, d.diagnosis_id, c.diagnosis_notes
FROM s_case c JOIN s_record r USING (no) JOIN public.tanilar d ON d.diagnosis_code = c.code;

INSERT INTO public.tetkik_sonuclari (examination_id, record_id, result_value, result_date, notes)
SELECT e.examination_id, r.record_id, c.result_value, r.examined_at + interval '1 day', c.result_notes
FROM s_case c JOIN s_record r USING (no) JOIN public.tetkikler e ON e.examination_name = c.examination
ORDER BY c.no;

INSERT INTO public.receteler (record_id, patient_id, doctor_id, prescription_date, notes)
SELECT r.record_id, r.patient_id, r.doctor_id, r.examined_at + interval '20 minutes',
       CASE WHEN c.follow_up THEN 'Kontrol randevusuna gelin.' ELSE 'Şikâyetler sürerse yeniden başvurun.' END
FROM s_case c JOIN s_record r USING (no) ORDER BY c.no;

INSERT INTO public.recete_kalemleri (prescription_id, medication_id, dosage, frequency, duration_days, instructions)
SELECT pr.prescription_id, m.medication_id, c.dosage, c.frequency, c.days, c.instructions
FROM s_case c JOIN s_record r USING (no)
JOIN public.receteler pr ON pr.record_id = r.record_id
JOIN public.ilaclar m ON m.medication_name = c.medication
ORDER BY c.no;

INSERT INTO public.ilac_kullanim_kayitlari (prescription_item_id, taken_at, status, notes)
SELECT i.prescription_item_id, pr.prescription_date + make_interval(days => step, hours => 2),
       CASE WHEN (r.no + step) % 7 = 0 THEN 'Atlandı' ELSE 'Alındı' END,
       CASE WHEN (r.no + step) % 7 = 0 THEN 'Unutuldu' END
FROM s_record r
JOIN public.receteler pr ON pr.record_id = r.record_id
JOIN public.recete_kalemleri i ON i.prescription_id = pr.prescription_id
CROSS JOIN generate_series(0, 2) step
WHERE step < i.duration_days
ORDER BY r.no, step;

-- ---------------------------------------------------------------- İleri tarihli randevular (prosedürlerle)
CREATE TEMP TABLE s_appointment (patient_no int, doctor_no int, workday int, slot int, priority text, status text,
                                 reason text) ON COMMIT DROP;
INSERT INTO s_appointment VALUES
    (1, 3, 6, 1, 'Normal', 'Planlandı', 'Demir tedavisi sonrası kontrol'),
    (2, 5, 9, 2, 'Normal', 'Onaylandı', 'Tansiyon kontrolü'),
    (3, 10, 12, 3, 'Normal', 'Planlandı', 'Akne tedavisi kontrolü'),
    (4, 19, 4, 0, 'Öncelikli', 'Onaylandı', 'Diyabet kontrolü'),
    (5, 23, 7, 4, 'Normal', 'Planlandı', 'Diz ağrısı kontrolü'),
    (6, 11, 1, 2, 'Normal', 'İptal Edildi', 'Ayak bileği kontrolü'),
    (7, 19, 14, 5, 'Normal', 'Planlandı', 'TSH sonucu değerlendirme'),
    (8, 6, 3, 1, 'Öncelikli', 'Onaylandı', 'Çarpıntı takibi'),
    (9, 13, 1, 3, 'Öncelikli', 'Onaylandı', 'İdrarda kan görülmesi'),
    (10, 17, 2, 0, 'Öncelikli', 'Planlandı', 'Şiddetli mide ağrısı'),
    (11, 7, 1, 1, 'Öncelikli', 'Onaylandı', 'Çift görme'),
    (12, 14, 2, 4, 'Öncelikli', 'Planlandı', 'Gebelikte baş ağrısı'),
    (13, 12, 8, 2, 'Normal', 'Planlandı', 'Fizik tedavi değerlendirmesi'),
    (14, 8, 1, 0, 'Öncelikli', 'Onaylandı', 'Gözde şiddetli kızarıklık'),
    (15, 18, 2, 3, 'Öncelikli', 'Onaylandı', 'Bir aydır süren öksürük'),
    (16, 16, 10, 1, 'Normal', 'Planlandı', 'Dört haftalık kontrol görüşmesi'),
    (17, 15, 5, 2, 'Normal', 'İptal Edildi', 'Boğaz ağrısı kontrolü'),
    (18, 24, 3, 0, 'Normal', 'Onaylandı', 'Dolgu tedavisi'),
    (19, 3, 3, 3, 'Normal', 'Planlandı', 'Akşamları ayaklarda şişme'),
    (20, 14, 11, 1, 'Normal', 'Planlandı', 'Kan sayımı kontrolü'),
    (21, 4, 6, 3, 'Normal', 'Planlandı', 'Mide yakınması kontrolü'),
    (22, 10, 5, 0, 'Normal', 'Onaylandı', 'Egzama kontrolü'),
    (23, 18, 9, 5, 'Normal', 'Planlandı', 'Solunum testi tekrarı'),
    (24, 1, 4, 2, 'Normal', 'İptal Edildi', 'Alerji ilacı yenileme'),
    (25, 22, 13, 1, 'Normal', 'Planlandı', 'Böbrek işlevi takibi'),
    (26, 7, 8, 0, 'Normal', 'Planlandı', 'Baş ağrısı kontrolü'),
    (27, 15, 2, 1, 'Normal', 'Onaylandı', 'Çocuk sağlığı izlemi'),
    (28, 8, 15, 4, 'Normal', 'Planlandı', 'Gözlük kontrolü'),
    (29, 12, 7, 1, 'Normal', 'Onaylandı', 'Diz için fizik tedavi değerlendirmesi'),
    (30, 17, 10, 5, 'Normal', 'Planlandı', 'Reflü kontrolü');

DO $$
DECLARE
    v_row record;
    v_day record;
    v_id  bigint;
BEGIN
    FOR v_row IN
        SELECT a.*, p.patient_id, d.doctor_id, pr.priority_id
        FROM s_appointment a
        JOIN s_patient sp ON sp.no = a.patient_no
        JOIN public.hastalar p ON p.national_id = sp.national_id
        JOIN s_doctor sd ON sd.no = a.doctor_no
        JOIN public.kullanicilar u ON u.username = sd.username
        JOIN public.doktorlar d ON d.user_id = u.user_id
        JOIN public.randevu_oncelikleri pr ON pr.priority_name = a.priority
        ORDER BY a.patient_no
    LOOP
        SELECT s.work_date, s.start_time INTO STRICT v_day
        FROM public.doktor_calisma_saatleri s
        WHERE s.doctor_id = v_row.doctor_id AND s.work_date > public.fn_hospital_now()::date
        ORDER BY s.work_date
        OFFSET v_row.workday LIMIT 1;

        v_id := NULL;
        CALL public.sp_create_appointment(v_row.patient_id, v_row.doctor_id, v_row.priority_id, v_day.work_date,
            v_day.start_time + make_interval(mins => v_row.slot * 30), v_row.reason, v_id);

        IF v_row.status = 'İptal Edildi' THEN
            CALL public.sp_cancel_appointment(v_id);
        ELSIF v_row.status = 'Onaylandı' THEN
            UPDATE public.randevular SET status_id = public.fn_appointment_status_id('Onaylandı')
            WHERE appointment_id = v_id;
        END IF;
    END LOOP;
END $$;
