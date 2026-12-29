package com.polat.smarthospital.enums;

import java.util.Arrays;
import java.util.List;

/** İlaç kullanım durumları; chk_med_logs_status kısıtındaki değerlerle aynıdır. */
public enum MedicationLogStatus {

    TAKEN("Alındı"),
    SKIPPED("Atlandı");

    private final String databaseValue;

    MedicationLogStatus(String databaseValue) {
        this.databaseValue = databaseValue;
    }

    public String getDatabaseValue() {
        return databaseValue;
    }

    public static List<String> databaseValues() {
        return Arrays.stream(values()).map(MedicationLogStatus::getDatabaseValue).toList();
    }
}
