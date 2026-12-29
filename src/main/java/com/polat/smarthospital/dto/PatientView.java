package com.polat.smarthospital.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.polat.smarthospital.entity.Patient;

/** Liste ve detay ekranında gösterilen hasta bilgisi. */
public record PatientView(Long id, String fullName, String nationalId, LocalDate birthDate, String gender,
                          String phone, String email, String address, LocalDateTime createdAt) {

    public static PatientView from(Patient patient) {
        return new PatientView(patient.getPatientId(), patient.getFirstName() + " " + patient.getLastName(),
                patient.getNationalId(), patient.getBirthDate(), patient.getGender(), patient.getPhone(),
                patient.getEmail(), patient.getAddress(), patient.getCreatedAt());
    }
}
