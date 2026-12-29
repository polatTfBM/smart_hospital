-- patients tablosunu users tablosuna bağlar; hasta girişi bu sütuna dayanır.
-- Sütun boş bırakılabilir: mevcut hastaların user_id değeri NULL olur, diğer verileri değişmez.
-- UNIQUE: bir hesap en fazla bir hastaya bağlanır.
-- ON DELETE SET NULL: hesap silinirse hasta kaydı korunur, yalnızca bağlantı kalkar.
BEGIN;

ALTER TABLE public.patients
    ADD COLUMN user_id bigint,
    ADD CONSTRAINT uq_patients_user_id UNIQUE (user_id),
    ADD CONSTRAINT fk_patients_user FOREIGN KEY (user_id)
        REFERENCES public.users (user_id) ON DELETE SET NULL;

COMMIT;

-- Geri alma (hesap bağlantıları silinir):
-- ALTER TABLE public.patients DROP COLUMN user_id;
