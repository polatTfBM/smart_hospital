package com.polat.smarthospital.repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import com.polat.smarthospital.enums.AppointmentState;

import lombok.RequiredArgsConstructor;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/** Doktorun çalışma günlerini ve boş saatlerini veritabanındaki kurallarla hesaplar. */
@Repository
@RequiredArgsConstructor
public class AvailabilityRepository {

    private static final String WORK_DATES = """
            SELECT DISTINCT s.work_date
            FROM doktor_calisma_saatleri s
            WHERE s.doctor_id = :doctorId
              AND s.is_available
              AND s.work_date + s.end_time > fn_hospital_now()
            ORDER BY s.work_date
            """;

    /** Trigger'larla aynı kural: aralığa sığan, geçmemiş ve doktorla hastanın başka randevusuyla çakışmayan saatler. */
    private static final String FREE_SLOTS = """
            SELECT DISTINCT slot.starts_at::time AS slot_time
            FROM doktor_calisma_saatleri s
            CROSS JOIN make_interval(mins => fn_appointment_slot_minutes()) AS length(value)
            CROSS JOIN LATERAL generate_series(
                s.work_date + s.start_time, s.work_date + s.end_time - length.value, length.value) AS slot(starts_at)
            WHERE s.doctor_id = :doctorId
              AND s.work_date = :date
              AND s.is_available
              AND slot.starts_at >= fn_hospital_now()
              AND NOT EXISTS (
                  SELECT 1
                  FROM randevular a
                  INNER JOIN randevu_durumlari st ON st.status_id = a.status_id
                  WHERE a.appointment_date = s.work_date
                    AND (a.doctor_id = s.doctor_id OR a.patient_id = :patientId)
                    AND st.status_name <> :cancelled
                    AND a.appointment_id IS DISTINCT FROM CAST(:excludedId AS bigint)
                    AND a.appointment_date + a.appointment_time < slot.starts_at + length.value
                    AND slot.starts_at < a.appointment_date + a.appointment_time + length.value)
            ORDER BY slot_time
            """;

    private final JdbcClient jdbcClient;

    /** Doktorun bugünden sonraki müsait çalışma günleri. */
    public List<LocalDate> findWorkDates(Long doctorId) {
        return jdbcClient.sql(WORK_DATES).param("doctorId", doctorId).query(LocalDate.class).list();
    }

    /**
     * Seçilebilir randevu saatleri.
     *
     * @param excludedAppointmentId düzenlenen randevu; kendi saatini dolu göstermemesi için, yoksa null
     */
    public List<LocalTime> findFreeSlots(Long doctorId, Long patientId, LocalDate date, Long excludedAppointmentId) {
        return jdbcClient.sql(FREE_SLOTS)
                .param("doctorId", doctorId)
                .param("patientId", patientId)
                .param("date", date)
                .param("cancelled", AppointmentState.CANCELLED.getStatusName())
                .param("excludedId", excludedAppointmentId)
                .query(LocalTime.class).list();
    }

    /** Randevu süresi (dakika); tek kaynak veritabanındaki fonksiyondur. */
    public int slotMinutes() {
        return jdbcClient.sql("SELECT fn_appointment_slot_minutes()").query(Integer.class).single();
    }

    /** Hastanenin yerel tarih ve saati. */
    public LocalDateTime now() {
        return jdbcClient.sql("SELECT fn_hospital_now()").query(LocalDateTime.class).single();
    }

    /** Hastanenin yerel tarihi. */
    public LocalDate today() {
        return jdbcClient.sql("SELECT fn_hospital_now()::date").query(LocalDate.class).single();
    }
}
