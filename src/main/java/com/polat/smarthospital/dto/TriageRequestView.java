package com.polat.smarthospital.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.polat.smarthospital.entity.Department;
import com.polat.smarthospital.entity.Patient;
import com.polat.smarthospital.entity.TriageRequest;
import com.polat.smarthospital.enums.TriageStatus;
import com.polat.smarthospital.enums.TriageUrgency;

/** Danışma ve hasta ekranlarında gösterilen başvuru. */
public record TriageRequestView(Long id, Long patientId, String patientName, LocalDate birthDate, String gender,
                                String phone, String complaint, String severity, int durationDays,
                                TriageUrgency urgency, String evaluation, Long departmentId, String departmentName,
                                Long appointmentId, String status, String resolutionNote, LocalDateTime createdAt,
                                LocalDateTime resolvedAt) {

    public static TriageRequestView from(TriageRequest request) {
        Patient patient = request.getPatient();
        Department department = request.getSuggestedDepartment();
        return new TriageRequestView(request.getRequestId(), patient.getPatientId(),
                patient.getFirstName() + " " + patient.getLastName(), patient.getBirthDate(), patient.getGender(),
                patient.getPhone(), request.getComplaint(), request.getSeverity(), request.getDurationDays(),
                TriageUrgency.fromDatabase(request.getUrgency()), request.getEvaluation(),
                department == null ? null : department.getDepartmentId(),
                department == null ? null : department.getDepartmentName(),
                request.getAppointment() == null ? null : request.getAppointment().getAppointmentId(),
                request.getStatus(), request.getResolutionNote(), request.getCreatedAt(), request.getResolvedAt());
    }

    public boolean pending() {
        return TriageStatus.PENDING.getDatabaseValue().equals(status);
    }

    public boolean emergency() {
        return urgency == TriageUrgency.EMERGENCY;
    }

    /** Öncelik rozetinin renk sınıfı. */
    public String urgencyClass() {
        return switch (urgency) {
            case EMERGENCY -> "badge-urgent";
            case SERIOUS -> "badge-planned";
            case UNCERTAIN -> "badge-cancelled";
        };
    }

    /** Durum rozetinin renk sınıfı. */
    public String statusClass() {
        if (pending()) {
            return "badge-planned";
        }
        return TriageStatus.ROUTED.getDatabaseValue().equals(status) ? "badge-done" : "badge-cancelled";
    }
}
