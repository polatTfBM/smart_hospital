package com.polat.smarthospital.dto;

import java.time.LocalDateTime;

import com.polat.smarthospital.entity.Doctor;
import com.polat.smarthospital.entity.MedicalRecord;
import com.polat.smarthospital.entity.Patient;

/** Muayene listesindeki satır. */
public record MedicalRecordRow(Long id, Long patientId, String patientName, String doctorName, String departmentName,
                               LocalDateTime examinationDate, String symptoms, boolean followUpRequired) {

    public static MedicalRecordRow from(MedicalRecord record) {
        Patient patient = record.getPatient();
        Doctor doctor = record.getDoctor();
        return new MedicalRecordRow(record.getRecordId(), patient.getPatientId(),
                patient.getFirstName() + " " + patient.getLastName(),
                doctor.getFirstName() + " " + doctor.getLastName(), doctor.getDepartment().getDepartmentName(),
                record.getExaminationDate(), record.getSymptoms(), record.isFollowUpRequired());
    }
}
