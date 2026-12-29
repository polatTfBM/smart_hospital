// Hesap formu: kimlik numarası alanını yalnızca hasta rolü seçiliyken gösterir.
(function () {
    'use strict';

    const role = document.getElementById('role');
    const field = document.querySelector('[data-role-field]');
    if (!role || !field) {
        return;
    }
    const update = () => {
        field.hidden = role.value !== field.dataset.roleField;
    };
    role.addEventListener('change', update);
    update();
})();
