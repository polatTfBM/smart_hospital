package com.polat.smarthospital.enums;

import java.util.Arrays;
import java.util.List;

/** Başvuru durumları; değerler chk_triage_status kısıtıyla aynıdır. */
public enum TriageStatus {

    PENDING("Bekliyor"),
    ROUTED("Yönlendirildi"),
    CLOSED("Kapatıldı");

    private final String databaseValue;

    TriageStatus(String databaseValue) {
        this.databaseValue = databaseValue;
    }

    public String getDatabaseValue() {
        return databaseValue;
    }

    public static List<String> databaseValues() {
        return Arrays.stream(values()).map(TriageStatus::getDatabaseValue).toList();
    }
}
