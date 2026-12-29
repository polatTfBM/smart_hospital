// Ana sayfa grafikleri: sayıları sayfadaki tablolardan okur ve Chart.js ile çizer.
(function () {
    'use strict';

    if (typeof Chart === 'undefined') {
        return; // Kitaplık yüklenemediyse tablolar açık kalır.
    }

    const MAX_LABEL = 24;
    const charts = [];

    function color(name) {
        return getComputedStyle(document.documentElement).getPropertyValue(name).trim();
    }

    function shorten(text) {
        return text.length > MAX_LABEL ? text.slice(0, MAX_LABEL - 1) + '…' : text;
    }

    function applyTheme(chart) {
        const { x, y } = chart.options.scales;
        chart.data.datasets[0].backgroundColor = color('--app-chart');
        [x, y].forEach((axis) => {
            axis.ticks.color = color('--app-muted');
            axis.grid.color = color('--app-line');
            axis.border.color = color('--app-line');
        });
    }

    function draw(panel) {
        const box = panel.querySelector('.chart-box');
        if (!box) {
            return;
        }
        const horizontal = panel.dataset.chart === 'horizontal';
        const rows = [...panel.querySelectorAll('tbody tr')];
        const labels = rows.map((row) => row.cells[0].textContent);
        const values = rows.map((row) => Number(row.cells[1].textContent));
        const unit = panel.querySelector('thead th:last-child').textContent;

        box.hidden = false;
        box.style.height = (horizontal ? Math.max(rows.length * 34 + 40, 170) : 240) + 'px';
        panel.querySelector('details').open = false;

        const valueAxis = { beginAtZero: true, ticks: { precision: 0 }, grid: {}, border: { display: false } };
        const labelAxis = {
            ticks: { autoSkip: !horizontal, maxRotation: 45, callback: (value, index) => shorten(labels[index]) },
            grid: { display: false },
            border: {},
        };
        const chart = new Chart(box.querySelector('canvas'), {
            type: 'bar',
            data: { labels, datasets: [{ label: unit, data: values, borderRadius: 4, maxBarThickness: 22 }] },
            options: {
                indexAxis: horizontal ? 'y' : 'x',
                animation: false,
                maintainAspectRatio: false,
                interaction: { mode: 'index', axis: horizontal ? 'y' : 'x', intersect: false },
                plugins: { legend: { display: false }, tooltip: { displayColors: false } },
                scales: horizontal ? { x: valueAxis, y: labelAxis } : { x: labelAxis, y: valueAxis },
            },
        });
        applyTheme(chart);
        chart.update();
        charts.push(chart);
    }

    Chart.defaults.font.family = getComputedStyle(document.body).fontFamily;
    document.querySelectorAll('[data-chart]').forEach(draw);

    // Tema düğmesine basılınca renkleri yeniler
    new MutationObserver(() => charts.forEach((chart) => {
        applyTheme(chart);
        chart.update();
    })).observe(document.documentElement, { attributes: true, attributeFilter: ['data-bs-theme'] });
})();
