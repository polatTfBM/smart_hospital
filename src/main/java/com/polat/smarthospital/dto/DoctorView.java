package com.polat.smarthospital.dto;

import com.polat.smarthospital.entity.Doctor;

/** Liste ve detay ekranında gösterilen doktor bilgisi. */
public record DoctorView(Long id, String fullName, Long departmentId, String departmentName, String specialization,
                         String phone, String username, String email, boolean accountActive) {

    public static DoctorView from(Doctor doctor) {
        return new DoctorView(doctor.getDoctorId(), doctor.getFirstName() + " " + doctor.getLastName(),
                doctor.getDepartment().getDepartmentId(), doctor.getDepartment().getDepartmentName(),
                doctor.getSpecialization(), doctor.getPhone(), doctor.getUser().getUsername(),
                doctor.getUser().getEmail(), doctor.getUser().isActive());
    }
}
