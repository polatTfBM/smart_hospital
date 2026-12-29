// Reçete formunda ilaç satırı ekleme, çıkarma ve ilaç arama.
(function () {
    'use strict';

    const form = document.getElementById('prescriptionForm');
    if (!form) {
        return;
    }
    const addButton = document.getElementById('addItem');
    const maxItems = 20;
    const rows = () => [...form.querySelectorAll('.rx-item')];

    // Türkçe karakter ve büyük harf farkını yok sayar
    const fold = (text) => text.toLocaleLowerCase('tr').normalize('NFD')
        .replace(/[\u0300-\u036f]/g, '').replace(/ı/g, 'i');

    // Sunucunun beklediği items[0], items[1] sırasını yeniden kurar
    function renumber() {
        rows().forEach((row, index) => {
            row.querySelector('[data-row-number]').textContent = String(index + 1);
            row.querySelectorAll('[name], [id], [for]').forEach((element) => {
                if (element.name) {
                    element.name = element.name.replace(/items\[\d+]/, `items[${index}]`);
                }
                ['id', 'for'].forEach((attribute) => {
                    const value = element.getAttribute(attribute);
                    if (value) {
                        element.setAttribute(attribute, value.replace(/^(items|search)\d+/, `$1${index}`));
                    }
                });
            });
            row.querySelector('[data-remove-item]').hidden = rows().length === 1;
        });
        addButton.disabled = rows().length >= maxItems;
    }

    addButton.addEventListener('click', () => {
        const last = rows().at(-1);
        const copy = last.cloneNode(true);
        copy.querySelectorAll('.invalid-feedback').forEach((message) => message.remove());
        copy.querySelectorAll('.is-invalid').forEach((field) => field.classList.remove('is-invalid'));
        copy.querySelectorAll('input, textarea, select').forEach((field) => { field.value = ''; });
        copy.querySelectorAll('option').forEach((option) => { option.hidden = false; });
        last.after(copy);
        renumber();
        copy.querySelector('[data-medication-search]').focus();
    });

    form.addEventListener('click', (event) => {
        const button = event.target.closest('[data-remove-item]');
        if (button && rows().length > 1) {
            button.closest('.rx-item').remove();
            renumber();
        }
    });

    // Yazılan metne uymayan ilaçları gizler; tek ilaç kalırsa onu seçer
    form.addEventListener('input', (event) => {
        if (!event.target.matches('[data-medication-search]')) {
            return;
        }
        const text = fold(event.target.value.trim());
        const select = event.target.closest('.rx-item').querySelector('select');
        const matches = [...select.options].filter((option) => {
            const visible = !option.value || fold(option.textContent).includes(text);
            option.hidden = !visible;
            return visible && option.value;
        });
        if (text && matches.length === 1) {
            select.value = matches[0].value;
        } else if (select.selectedOptions[0]?.hidden) {
            select.value = '';
        }
    });

    // Arama kutusunda Enter formu göndermesin
    form.addEventListener('keydown', (event) => {
        if (event.key === 'Enter' && event.target.matches('[data-medication-search]')) {
            event.preventDefault();
        }
    });

    renumber();
})();
