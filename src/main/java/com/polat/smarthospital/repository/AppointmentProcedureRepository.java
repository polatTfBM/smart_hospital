package com.polat.smarthospital.repository;

import java.time.LocalDate;
import java.time.LocalTime;

import lombok.RequiredArgsConstructor;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Randevu alma ve iptal için stored procedure çağrıları. */
@Repository
@RequiredArgsConstructor
public class AppointmentProcedureRepository {

    private static final String CREATE_APPOINTMENT = "CALL public.sp_create_appointment(?, ?, ?, ?, ?, ?, NULL)";
    private static final String CANCEL_APPOINTMENT = "CALL public.sp_cancel_appointment(?)";

    private final JdbcTemplate jdbcTemplate;

    /** Randevuyu sp_create_appointment ile ekler ve INOUT parametresiyle dönen kimliği verir. */
    public Long create(Long patientId, Long doctorId, Long priorityId, LocalDate date, LocalTime time, String reason) {
        return jdbcTemplate.queryForObject(CREATE_APPOINTMENT, Long.class,
                patientId, doctorId, priorityId, date, time, reason);
    }

    /** Randevuyu sp_cancel_appointment ile silmeden iptal eder. */
    public void cancel(Long appointmentId) {
        jdbcTemplate.update(CANCEL_APPOINTMENT, appointmentId);
    }
}
