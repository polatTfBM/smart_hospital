-- Uygulamanın kullandığı dört rolü ekler. Var olan satırlara dokunmaz, tekrar çalıştırılabilir.
BEGIN;

INSERT INTO public.roller (role_name)
VALUES ('ADMIN'), ('DOCTOR'), ('RECEPTIONIST'), ('PATIENT')
ON CONFLICT (role_name) DO NOTHING;

COMMIT;
