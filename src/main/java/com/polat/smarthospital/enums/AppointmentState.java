package com.polat.smarthospital.enums;

import java.util.List;

/** Randevu durumları; adlar randevu_durumlari.status_name değerleriyle aynıdır, kimlik koda yazılmaz. */
public enum AppointmentState {

    PLANNED("Planlandı"),
    CONFIRMED("Onaylandı"),
    COMPLETED("Tamamlandı"),
    CANCELLED("İptal Edildi");

    /** Henüz sonuçlanmamış durumlar; yalnızca bu randevular değiştirilebilir veya iptal edilebilir. */
    public static final List<String> OPEN_NAMES = List.of(PLANNED.statusName, CONFIRMED.statusName);

    private final String statusName;

    AppointmentState(String statusName) {
        this.statusName = statusName;
    }

    public String getStatusName() {
        return statusName;
    }

    public static boolean isOpen(String statusName) {
        return OPEN_NAMES.contains(statusName);
    }
}
