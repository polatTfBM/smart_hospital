package com.polat.smarthospital.dto;

import java.util.List;

/** Rolün ana sayfası: kısayollar, sayı kartları, listeler ve grafikler. Boş bölümler ekranda yer almaz. */
public record DashboardView(List<Action> actions, List<Card> cards, List<Section> sections, List<Chart> charts) {

    /** Sayfa başındaki kısayol düğmesi. */
    public record Action(String label, String url, String icon, boolean primary) {
    }

    /** Sayı kartı; url null ise sayıyla birebir eşleşen bir liste yoktur ve kart tıklanmaz. */
    public record Card(String label, long value, String note, String icon, String url) {
    }

    /** Kısa liste; url bütün kayıtların bulunduğu sayfadır. */
    public record Section(String title, String url, String emptyText, List<Row> rows) {
    }

    /** Liste satırı; badge ve url null olabilir. */
    public record Row(String title, String detail, String badge, String badgeClass, String url) {
    }

    /** Tek serili çubuk grafik; horizontal uzun adlı kategoriler içindir. */
    public record Chart(String title, String note, String labelHeader, String valueHeader, boolean horizontal,
                        List<Point> points) {

        public boolean hasData() {
            return points.stream().anyMatch(point -> point.value() > 0);
        }
    }

    public record Point(String label, long value) {
    }
}
