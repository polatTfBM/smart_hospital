package com.polat.smarthospital.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import com.polat.smarthospital.entity.Appointment;
import com.polat.smarthospital.entity.Doctor;
import com.polat.smarthospital.entity.Patient;
import com.polat.smarthospital.enums.AppointmentState;

/** Liste, takvim ve detay ekranında gösterilen randevu; open, randevunun hâlâ değiştirilebildiğini söyler. */
public record AppointmentView(Long id, Long patientId, String patientName, Long doctorId, String doctorName,
                              String departmentName, LocalDate date, String dateLabel, LocalTime time,
                              String priorityName, String statusName, String reason, LocalDateTime createdAt,
                              boolean open, boolean completed) {

    public static AppointmentView from(Appointment appointment) {
        Patient patient = appointment.getPatient();
        Doctor doctor = appointment.getDoctor();
        String status = appointment.getStatus().getStatusName();
        return new AppointmentView(appointment.getAppointmentId(), patient.getPatientId(),
                patient.getFirstName() + " " + patient.getLastName(), doctor.getDoctorId(),
                doctor.getFirstName() + " " + doctor.getLastName(), doctor.getDepartment().getDepartmentName(),
                appointment.getAppointmentDate(), DateLabels.withDay(appointment.getAppointmentDate()),
                appointment.getAppointmentTime(), appointment.getPriority().getPriorityName(), status,
                appointment.getReason(), appointment.getCreatedAt(), AppointmentState.isOpen(status),
                AppointmentState.COMPLETED.getStatusName().equals(status));
    }

    /** Durum rozetinin renk sınıfı. */
    public String statusClass() {
        if (completed) {
            return "badge-done";
        }
        if (!open) {
            return "badge-cancelled";
        }
        return AppointmentState.CONFIRMED.getStatusName().equals(statusName) ? "badge-confirmed" : "badge-planned";
    }
}
