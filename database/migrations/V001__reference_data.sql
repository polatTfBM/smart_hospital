-- Smart Hospital: randevu durumları ve öncelikleri (başlangıç verisi)
-- Trigger ve prosedürler durumları bu ADLARLA arar; kimlik (ID) değeri koda yazılmaz.
-- Var olan satırları değiştirmez, tekrar çalıştırılabilir.

INSERT INTO public.randevu_durumlari (status_name) VALUES
    ('Planlandı'),
    ('Onaylandı'),
    ('Tamamlandı'),
    ('İptal Edildi')
ON CONFLICT DO NOTHING;

INSERT INTO public.randevu_oncelikleri (priority_name, priority_level, description) VALUES
    ('Normal',    1, 'Rutin randevu'),
    ('Öncelikli', 2, 'Kısa sürede görülmesi gereken hasta'),
    ('Acil',      3, 'Acil değerlendirme gereken hasta')
ON CONFLICT DO NOTHING;
