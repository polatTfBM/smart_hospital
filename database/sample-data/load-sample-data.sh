#!/bin/sh
# Örnek verileri .env dosyasındaki veritabanına tek işlemde ekler; hata olursa hiçbiri kalmaz.
# Önce database/migrations altındaki geçişler çalıştırılmış olmalıdır.
# --replace-old: önce eski 'ornek.*' hesaplarını ve onlara bağlı kayıtları siler (delete-old-sample-data.sql).
# Örnek hesapların rol parolaları Git'e girmeyen .env.demo dosyasından okunur; dosyada yoksa rastgele üretilir.
set -eu
umask 077
cd "$(dirname "$0")/../.."

[ -f .env ] && { set -a; . ./.env; set +a; }
: "${DB_USERNAME:?DB_USERNAME tanımlı değil}" "${DB_PASSWORD:?DB_PASSWORD tanımlı değil}"
DB_URL="${DB_URL:-jdbc:postgresql://localhost:5432/smart_hospital}"
PSQL="${PSQL:-$(command -v psql || echo /Library/PostgreSQL/17/bin/psql)}"

DEMO_DOCTOR_PASSWORD='' DEMO_RECEPTION_PASSWORD='' DEMO_PATIENT_PASSWORD=''
[ -f .env.demo ] && . ./.env.demo
new_password() { LC_ALL=C tr -dc 'A-HJ-NP-Za-km-z2-9' < /dev/urandom | head -c 14; }
hash() { printf '%s\n' "$1" | htpasswd -niBC 10 ornek | cut -d: -f2 | tr -d '\r\n'; }
[ -n "$DEMO_DOCTOR_PASSWORD" ] || DEMO_DOCTOR_PASSWORD="$(new_password)"
[ -n "$DEMO_RECEPTION_PASSWORD" ] || DEMO_RECEPTION_PASSWORD="$(new_password)"
[ -n "$DEMO_PATIENT_PASSWORD" ] || DEMO_PATIENT_PASSWORD="$(new_password)"

{
    printf "SET app.doctor_hash = '%s';\n" "$(hash "$DEMO_DOCTOR_PASSWORD")"
    printf "SET app.reception_hash = '%s';\n" "$(hash "$DEMO_RECEPTION_PASSWORD")"
    printf "SET app.patient_hash = '%s';\n" "$(hash "$DEMO_PATIENT_PASSWORD")"
    [ "${1:-}" != --replace-old ] || cat database/sample-data/delete-old-sample-data.sql
    cat database/sample-data/sample-data.sql database/sample-data/sample-triage-requests.sql
} | PGUSER="$DB_USERNAME" PGPASSWORD="$DB_PASSWORD" \
    "$PSQL" "${DB_URL#jdbc:}" -X -q -v ON_ERROR_STOP=1 --single-transaction -f -

{
    echo "# Örnek hesapların rol parolaları. Git'e eklenmez."
    echo "DEMO_DOCTOR_PASSWORD=$DEMO_DOCTOR_PASSWORD"
    echo "DEMO_RECEPTION_PASSWORD=$DEMO_RECEPTION_PASSWORD"
    echo "DEMO_PATIENT_PASSWORD=$DEMO_PATIENT_PASSWORD"
} > .env.demo
echo "Örnek veriler eklendi. Parolalar: .env.demo"
