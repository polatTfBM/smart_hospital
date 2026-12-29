package com.polat.smarthospital.dto;

import java.time.LocalDate;

import lombok.Getter;
import lombok.Setter;

import org.springframework.format.annotation.DateTimeFormat;

/** Randevu ekranında adım adım yapılan seçimler; adres parametresi olarak taşınır. */
@Getter
@Setter
public class BookingSelection {

    private String patientSearch = "";
    private Long patientId;

    /** Randevu bir şikâyet başvurusundan açılıyorsa başvurunun kimliği. */
    private Long requestId;
    private Long departmentId;
    private Long doctorId;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate date;

    /** Hatalı gönderimde ekranı formdaki seçimlerle yeniden kurar. */
    public static BookingSelection from(AppointmentForm form) {
        BookingSelection selection = new BookingSelection();
        selection.setPatientId(form.getPatientId());
        selection.setRequestId(form.getRequestId());
        selection.setDoctorId(form.getDoctorId());
        selection.setDate(form.getDate());
        return selection;
    }
}
