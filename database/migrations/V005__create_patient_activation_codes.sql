-- Hastanede kaydı olup giriş hesabı olmayan hastalar için etkinleştirme kodları.
-- Kodun kendisi saklanmaz, yalnızca BCrypt özeti saklanır. Hasta başına tek satır vardır; yeni kod eskisinin yerine geçer.
-- Mevcut tabloları değiştirmez.
BEGIN;

CREATE TABLE public.patient_activation_codes (
    code_id         bigint GENERATED ALWAYS AS IDENTITY,
    patient_id      bigint NOT NULL,
    code_hash       text NOT NULL,
    created_by      bigint,
    created_at      timestamp DEFAULT CURRENT_TIMESTAMP NOT NULL,
    expires_at      timestamp NOT NULL,
    used_at         timestamp,
    failed_attempts integer DEFAULT 0 NOT NULL,
    CONSTRAINT patient_activation_codes_pkey PRIMARY KEY (code_id),
    CONSTRAINT uq_activation_patient UNIQUE (patient_id),
    CONSTRAINT chk_activation_attempts CHECK (failed_attempts BETWEEN 0 AND 5),
    CONSTRAINT fk_activation_patient FOREIGN KEY (patient_id)
        REFERENCES public.patients (patient_id) ON DELETE CASCADE,
    CONSTRAINT fk_activation_created_by FOREIGN KEY (created_by)
        REFERENCES public.users (user_id) ON DELETE SET NULL
);

COMMIT;

-- Geri alma (kodlar silinir, açılmış hesaplar etkilenmez):
-- DROP TABLE public.patient_activation_codes;
