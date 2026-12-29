// Kayıtlı temayı sayfa çizilmeden önce uygular.
(function () {
    'use strict';
    let theme = null;
    try {
        theme = localStorage.getItem('theme');
    } catch (error) {
        // Tarayıcı depolamaya izin vermiyorsa sistem teması kullanılır.
    }
    if (theme !== 'dark' && theme !== 'light') {
        theme = matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light';
    }
    document.documentElement.dataset.bsTheme = theme;
})();
