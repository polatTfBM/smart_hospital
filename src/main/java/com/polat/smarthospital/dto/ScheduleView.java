package com.polat.smarthospital.dto;

import java.time.LocalDate;
import java.time.LocalTime;

import com.polat.smarthospital.entity.Doctor;
import com.polat.smarthospital.entity.DoctorSchedule;

/** Liste ve detay ekranında gösterilen çalışma aralığı. */
public record ScheduleView(Long id, String doctorName, String departmentName, LocalDate workDate, String dateLabel,
                           LocalTime startTime, LocalTime endTime, boolean available) {

    public static ScheduleView from(DoctorSchedule schedule) {
        Doctor doctor = schedule.getDoctor();
        return new ScheduleView(schedule.getScheduleId(), doctor.getFirstName() + " " + doctor.getLastName(),
                doctor.getDepartment().getDepartmentName(), schedule.getWorkDate(),
                DateLabels.withDay(schedule.getWorkDate()), schedule.getStartTime(), schedule.getEndTime(),
                schedule.isAvailable());
    }
}
