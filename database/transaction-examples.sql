-- Smart Hospital: INSERT, UPDATE, DELETE ve TRANSACTION örneği
-- Bütün değişiklikler sonda ROLLBACK ile geri alınır; tabloda veri kalmaz.
-- (Sequence sayacı geri alınmaz, bu yüzden sonraki kimliklerde boşluk olabilir.)
-- Çalıştırma: psql -d smart_hospital -v ON_ERROR_STOP=1 -f transaction-examples.sql
BEGIN;

-- T1. INSERT: yeni bölüm
INSERT INTO bolumler (department_name, description)
VALUES ('TEST Uyku Bozuklukları', 'İşlem örneği')
RETURNING department_id, department_name;

-- T2. UPDATE: açıklamayı değiştir
UPDATE bolumler
SET description = 'İşlem örneği (güncellendi)'
WHERE department_name = 'TEST Uyku Bozuklukları'
RETURNING department_name, description;

-- T3. SAVEPOINT: silmeyi yap, sonra yalnızca bu adımı geri al
SAVEPOINT before_delete;
DELETE FROM bolumler
WHERE department_name = 'TEST Uyku Bozuklukları'
RETURNING department_name AS deleted_department;
ROLLBACK TO SAVEPOINT before_delete;

-- T4. Silme geri alındığı için bölüm hâlâ görünür (beklenen: 1)
SELECT count(*) AS after_savepoint FROM bolumler WHERE department_name = 'TEST Uyku Bozuklukları';

ROLLBACK;

-- T5. İşlem bütünüyle geri alındı (beklenen: 0)
SELECT count(*) AS after_rollback FROM bolumler WHERE department_name = 'TEST Uyku Bozuklukları';
