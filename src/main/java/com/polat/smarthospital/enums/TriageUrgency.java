package com.polat.smarthospital.enums;

/** Başvurunun önceliği, en acilden başlayarak; değerler chk_triage_urgency kısıtıyla aynıdır. */
public enum TriageUrgency {

    EMERGENCY("Acil", "Acil"),
    SERIOUS("Ciddi", "Öncelikli"),
    UNCERTAIN("Belirsiz", "Normal");

    private final String databaseValue;
    private final String priorityName;

    TriageUrgency(String databaseValue, String priorityName) {
        this.databaseValue = databaseValue;
        this.priorityName = priorityName;
    }

    public String getDatabaseValue() {
        return databaseValue;
    }

    /** Başvurudan açılan randevuda önerilen randevu_oncelikleri.priority_name değeri. */
    public String getPriorityName() {
        return priorityName;
    }

    public static TriageUrgency fromDatabase(String value) {
        for (TriageUrgency urgency : values()) {
            if (urgency.databaseValue.equals(value)) {
                return urgency;
            }
        }
        throw new IllegalArgumentException("Bilinmeyen başvuru önceliği: " + value);
    }
}
