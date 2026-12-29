package com.polat.smarthospital.dto;

import java.time.LocalDate;
import java.util.List;

/** Haftalık takvimde bir gün ve o günün randevuları. */
public record CalendarDay(LocalDate date, String label, boolean today, List<AppointmentView> appointments) {
}
