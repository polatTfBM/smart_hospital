// Ortak arayüz davranışları.
(function () {
    'use strict';

    const root = document.documentElement;

    function remember(key, value) {
        try {
            localStorage.setItem(key, value);
        } catch (error) {
            // Depolama kapalıysa seçim yalnızca bu sayfada geçerli olur.
        }
    }

    // Tema düğmesi
    document.getElementById('themeToggle').addEventListener('click', () => {
        const theme = root.dataset.bsTheme === 'dark' ? 'light' : 'dark';
        root.dataset.bsTheme = theme;
        remember('theme', theme);
    });

    // Masaüstünde menüyü gizleme ve gösterme
    const sidebarToggle = document.getElementById('sidebarToggle');
    sidebarToggle.addEventListener('click', () => {
        const hidden = document.body.classList.toggle('sidebar-hidden');
        sidebarToggle.setAttribute('aria-expanded', String(!hidden));
    });

    // Filtre değişince listeyi yeniler
    document.querySelectorAll('[data-auto-submit]').forEach((select) => {
        select.addEventListener('change', () => select.form.requestSubmit());
    });

    // Silme penceresini tıklanan kayda göre doldurur
    const deleteModal = document.getElementById('deleteModal');
    if (deleteModal) {
        deleteModal.addEventListener('show.bs.modal', (event) => {
            const button = event.relatedTarget;
            deleteModal.querySelector('form').action = button.dataset.deleteUrl;
            deleteModal.querySelector('[data-delete-name]').textContent = button.dataset.name;
        });
    }

    // Diğer onay pencerelerini (örneğin randevu iptali) tıklanan kayda göre doldurur
    document.querySelectorAll('[data-confirm-modal]').forEach((modal) => {
        modal.addEventListener('show.bs.modal', (event) => {
            modal.querySelector('form').action = event.relatedTarget.dataset.confirmUrl;
            modal.querySelector('[data-confirm-name]').textContent = event.relatedTarget.dataset.name;
        });
    });

    // Gönderilen formda yüklenme göstergesi; çift gönderimi de önler
    document.querySelectorAll('form').forEach((form) => {
        form.addEventListener('submit', () => {
            const button = form.querySelector('button[type="submit"]');
            if (button) {
                button.disabled = true;
                button.insertAdjacentHTML('afterbegin',
                    '<span class="spinner-border spinner-border-sm" aria-hidden="true"></span>');
            }
        });
    });

    // Tarayıcının geri düğmesiyle dönülünce düğmeleri yeniden açar
    window.addEventListener('pageshow', (event) => {
        if (event.persisted) {
            document.querySelectorAll('button[type="submit"]').forEach((button) => {
                button.disabled = false;
                button.querySelector('.spinner-border')?.remove();
            });
        }
    });

    // Kopyalama düğmesi; tarayıcı desteklemiyorsa gizli kalır, metin elle seçilebilir
    document.querySelectorAll('[data-copy-target]').forEach((button) => {
        if (!navigator.clipboard) {
            return;
        }
        const target = document.getElementById(button.dataset.copyTarget);
        button.hidden = false;
        button.addEventListener('click', async () => {
            try {
                await navigator.clipboard.writeText(target.textContent.trim());
                button.textContent = 'Kopyalandı';
            } catch (error) {
                getSelection().selectAllChildren(target);
                button.textContent = 'Kopyalanamadı, kod seçildi';
            }
        });
    });

    // Başarı bildirimini bir süre sonra kapatır
    document.querySelectorAll('[data-autohide]').forEach((toast) => {
        setTimeout(() => bootstrap.Toast.getOrCreateInstance(toast).hide(), 5000);
    });

    // Hatalı formda ilk hatalı alana odaklanır
    document.querySelector('.is-invalid')?.focus();
})();
