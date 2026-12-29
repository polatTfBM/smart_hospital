package com.polat.smarthospital.dto;

import java.util.List;

/** Randevu ekranındaki seçim kutularının, yapılan seçimlere göre daraltılmış içeriği. */
public record BookingOptions(List<SelectOption> patients, List<SelectOption> departments, List<SelectOption> doctors,
                             List<SelectOption> dates, List<String> times, List<SelectOption> priorities,
                             List<SelectOption> statuses, int slotMinutes) {
}
