# Smart Hospital: Hastane Yönetim Sistemi

Gazi Üniversitesi BMT-311 Veri Tabanı dersi dönem projesi. Hasta, doktor, randevu, muayene, tetkik ve reçete kayıtlarını PostgreSQL üzerinde yöneten, Türkçe arayüzlü bir web uygulamasıdır. İş kurallarının bir bölümü veritabanında trigger ve stored procedure ile uygulanır.

![Yönetici ana sayfası](docs/screenshots/yonetici-ana-sayfa.png)

## İçindekiler

- [Özellikler](#özellikler)
- [Teknolojiler](#teknolojiler)
- [Veritabanı](#veritabanı)
- [Kurulum](#kurulum)
- [Testler](#testler)
- [Klasör yapısı](#klasör-yapısı)
- [Bilinen eksikler ve sınırlar](#bilinen-eksikler-ve-sınırlar)

## Özellikler

| Rol | Yapabildikleri |
|---|---|
| Yönetici (`ADMIN`) | Kullanıcı, hasta, doktor, bölüm, çalışma saati, ilaç, tanı ve tetkik kayıtlarını ekler, düzenler, siler ve arar; randevuları ve şikâyet başvurularını yönetir; rolleri listeler |
| Doktor (`DOCTOR`) | Kendi randevularını ve hastalarını görür; muayene kaydı açar, tanı ve tetkik sonucu ekler, reçete yazar |
| Danışma (`RECEPTIONIST`) | Hasta kaydı açar ve günceller; randevu oluşturur, taşır, iptal eder; şikâyet başvurularını sonuçlandırır; doktor ve bölümleri görüntüler |
| Hasta (`PATIENT`) | Randevu alır ve iptal eder; kendi muayene, tetkik ve reçetelerini görür; ilaç kullanımını kaydeder; şikâyetini yazıp bölüm önerisi alır |

- **Ana sayfa:** Her rol için ayrı özet kartları ve Chart.js grafikleri vardır. Veriler PostgreSQL'den gelir.
- **Randevu:** Yalnızca doktorun çalışma saatlerindeki boş saatler seçilebilir. Geçmiş tarih ve çakışan randevu veritabanında da engellenir.
- **Şikâyet yönlendirme:** Hastanın yazdığı metin, [`rules.json`](src/main/resources/triage/rules.json) içindeki sabit kurallarla bir bölüme eşlenir. Tanı koymaz. Acil belirtide 112 uyarısı gösterir, belirsiz şikâyetleri danışmaya iletir.
- **Hesap açma:** Yeni hastalar kayıt formunu kullanır. Hastanede kaydı olup hesabı olmayan hastalar, danışmadan aldıkları etkinleştirme koduyla hesap açar.
- **Güvenlik:** Parolalar BCrypt özetiyle saklanır. Sayfalar role göre yetkilendirilir, formlarda CSRF koruması vardır.
- **Arayüz:** Mobil uyumludur, açık ve koyu tema seçeneği vardır.

| Randevu oluşturma | Muayene detayı |
|---|---|
| ![Randevu oluşturma](docs/screenshots/randevu-olusturma.png) | ![Muayene detayı](docs/screenshots/muayene-detayi.png) |

## Teknolojiler

- Java 21, Spring Boot 4.2.1 (Spring MVC, Spring Data JPA, Spring Security, Validation), Maven
- PostgreSQL 17, PL/pgSQL
- Thymeleaf, Bootstrap 5, Chart.js, Lucide ikonları

## Veritabanı

| Nesne | Sayı |
|---|---|
| Tablo | 21 |
| View | 9 |
| Trigger | 5 |
| Stored procedure | 5 |
| Index | 56 (birincil anahtar ve UNIQUE index'leri dahil) |

Proje 19 tabloyla başladı; `sikayet_basvurulari` ve `hasta_etkinlestirme_kodlari` sonradan eklendi. Tablo adları Türkçe, sütun adları İngilizcedir. Bütün sütunlar ve kısıtlar [veri sözlüğünde](docs/data-dictionary/veritabani-semasi.md) yer alır.

| Trigger | Görevi |
|---|---|
| `trg_check_doctor_schedule` | Randevunun doktorun çalışma saatine uymasını sağlar |
| `trg_check_appointment_conflict` | Doktorun veya hastanın çakışan randevusunu engeller |
| `trg_check_appointment_date` | Geçmiş tarihe randevu verilmesini engeller |
| `trg_update_appointment_status` | Muayene kaydı açılınca randevuyu tamamlandı yapar |
| `trg_validate_prescription` | Reçetedeki hasta ve doktorun muayene kaydıyla uyuşmasını denetler |

| Stored procedure | Görevi |
|---|---|
| `sp_register_patient` | Hasta kaydı oluşturur |
| `sp_create_appointment` | Uygunluğu denetleyip randevu oluşturur |
| `sp_cancel_appointment` | Randevuyu iptal eder |
| `sp_create_medical_record` | Muayene kaydı oluşturur |
| `sp_create_prescription` | Reçeteyi ilaç satırlarıyla birlikte oluşturur |

## Kurulum

### Gereksinimler

- JDK 21 veya üzeri
- PostgreSQL 17 ve `psql` komutu
- Örnek veriler için `sh` ve `htpasswd`. macOS'ta hazır gelir; Debian ve Ubuntu'da `apache2-utils` paketindedir.

Maven'ı ayrıca kurmak gerekmez, `mvnw` ilk çalıştırmada indirir. Kurulum macOS üzerinde, boş bir veritabanında denenmiştir; Windows ve Linux'ta denenmemiştir.

### 1. Veritabanını oluşturun

Komutları proje klasöründe çalıştırın. Bu dosyalar yalnızca **boş** bir veritabanı içindir.

```bash
createdb -U postgres smart_hospital
```

```bash
psql -U postgres -d smart_hospital -X -v ON_ERROR_STOP=1 \
  -f database/schema.sql \
  -f database/constraints.sql \
  -f database/migrations/V001__reference_data.sql \
  -f database/migrations/V002__seed_roles.sql \
  -f database/functions.sql \
  -f database/triggers.sql \
  -f database/procedures.sql \
  -f database/views.sql \
  -f database/indexes.sql
```

`V003`–`V006` geçişlerini çalıştırmayın; sonuçları `schema.sql` ve `constraints.sql` içinde zaten vardır.

### 2. Bağlantı bilgilerini yazın

```bash
cp .env.example .env
```

`.env` dosyasını açıp doldurun:

| Değişken | Açıklama |
|---|---|
| `DB_URL` | Veritabanı adresi |
| `DB_USERNAME`, `DB_PASSWORD` | PostgreSQL kullanıcı adı ve parolası |
| `APP_ADMIN_USERNAME`, `APP_ADMIN_EMAIL`, `APP_ADMIN_PASSWORD` | İlk yönetici hesabı. Hiç yönetici yoksa uygulama açılırken oluşturulur |

`.env` Git'e eklenmez. Parolaları başka bir dosyaya yazmayın.

### 3. Örnek verileri ekleyin (isteğe bağlı)

```bash
sh database/sample-data/load-sample-data.sh
```

Betik doktor, danışma ve hasta rolleri için birer parola üretip Git'e eklenmeyen `.env.demo` dosyasına yazar. Örnek kullanıcı adları: `dr.hulya.erdem`, `danisma.zehra`, `zeynep.arslan`. Bütün kişiler, kimlik numaraları ve tıbbi bilgiler uydurmadır.

### 4. Uygulamayı başlatın

```bash
./mvnw spring-boot:run
```

Tarayıcıda <http://localhost:8080> adresini açın. Windows'ta `mvnw.cmd spring-boot:run` kullanılır.

## Testler

Bazı testler bağlandıkları veritabanına kayıt yazar. Testleri asıl veritabanında değil, 1. adımdaki dosyalarla kurulmuş ayrı bir veritabanında çalıştırın:

```bash
DB_URL=jdbc:postgresql://localhost:5432/smart_hospital_test ./mvnw test
```

Trigger ve procedure denemeleri `database/test-queries.sql` dosyasındadır; işlem sonunda bütün değişiklikler geri alınır:

```bash
psql -U postgres -d smart_hospital -v ON_ERROR_STOP=1 -f database/test-queries.sql
```

## Klasör yapısı

```text
smart_hospital/
├── database/            SQL dosyaları: tablolar, kısıtlar, trigger, procedure, view, index, sorgular
│   ├── migrations/      Veritabanı geçişleri
│   ├── rollback/        Tablo adı geçişini geri alma
│   └── sample-data/     Uydurma örnek veriler
├── docs/                Veri sözlüğü, ER ve UML diyagramları, sorgu çıktıları, ekran görüntüleri
└── src/
    ├── main/java/       controller, service, repository, entity, dto, security, config, validation, exception, enums
    ├── main/resources/  Thymeleaf sayfaları, CSS, JavaScript, yönlendirme kuralları
    └── test/java/       Testler
```

## Bilinen eksikler ve sınırlar

- Randevu öncelikleri ve durumları için yönetim ekranı yoktur; değerler `V001__reference_data.sql` ile eklenir. Roller yalnızca listelenir.
- Muayene kaydı yalnızca bir randevu üzerinden açılır.
- Randevu süresi 30 dakika olarak sabittir.
- `docs/uml-diagram/` içindeki UML diyagramı tabloların eski İngilizce adlarını gösterir. Güncel adlar veri sözlüğündedir.
- Uygulama eğitim amaçlıdır; gerçek hasta verisiyle kullanılmamalıdır.
