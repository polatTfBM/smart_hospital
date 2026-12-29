package com.polat.smarthospital.repository;

import com.polat.smarthospital.entity.Patient;

import lombok.RequiredArgsConstructor;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Hasta kaydı için veritabanındaki stored procedure çağrısı. */
@Repository
@RequiredArgsConstructor
public class PatientProcedureRepository {

    private static final String REGISTER_PATIENT = "CALL public.sp_register_patient(?, ?, ?, ?, ?, ?, ?, ?, NULL)";

    private final JdbcTemplate jdbcTemplate;

    /** Hastayı sp_register_patient ile ekler ve INOUT parametresiyle dönen kimliği verir. */
    public Long register(Patient patient) {
        return jdbcTemplate.queryForObject(REGISTER_PATIENT, Long.class,
                patient.getNationalId(), patient.getFirstName(), patient.getLastName(), patient.getBirthDate(),
                patient.getGender(), patient.getPhone(), patient.getEmail(), patient.getAddress());
    }
}
