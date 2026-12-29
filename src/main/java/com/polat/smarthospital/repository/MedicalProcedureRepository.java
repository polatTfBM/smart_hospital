package com.polat.smarthospital.repository;

import lombok.RequiredArgsConstructor;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Muayene ve reçete için stored procedure çağrıları. */
@Repository
@RequiredArgsConstructor
public class MedicalProcedureRepository {

    /** Hasta ve doktor NULL verilir; prosedür ikisini de randevudan alır. */
    private static final String CREATE_RECORD =
            "CALL public.sp_create_medical_record(?, NULL, NULL, ?, ?, ?, NULL)";
    private static final String CREATE_PRESCRIPTION = "CALL public.sp_create_prescription(?, ?, ?::jsonb, NULL)";

    private final JdbcTemplate jdbcTemplate;

    /** Muayeneyi sp_create_medical_record ile ekler; trigger randevuyu "Tamamlandı" yapar. */
    public Long createRecord(Long appointmentId, String symptoms, String examinationNotes, boolean followUpRequired) {
        return jdbcTemplate.queryForObject(CREATE_RECORD, Long.class,
                appointmentId, symptoms, examinationNotes, followUpRequired);
    }

    /** Reçeteyi ve JSON dizisi olarak verilen ilaçları sp_create_prescription ile tek işlemde ekler. */
    public Long createPrescription(Long recordId, String notes, String itemsJson) {
        return jdbcTemplate.queryForObject(CREATE_PRESCRIPTION, Long.class, recordId, notes, itemsJson);
    }
}
