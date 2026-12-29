package com.polat.smarthospital.repository;

import java.time.LocalDate;
import java.util.List;

import com.polat.smarthospital.enums.AppointmentState;

import lombok.RequiredArgsConstructor;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Ana sayfadaki sayıları ve grafik verilerini tek sorguda toplar; bütün sorgular salt okunurdur.
 * doctorId veya patientId null ise o filtre uygulanmaz.
 */
@Repository
@RequiredArgsConstructor
public class DashboardRepository {

    private static final String HOSPITAL_TOTALS = """
            SELECT (SELECT count(*) FROM hastalar)              AS patients,
                   (SELECT count(*) FROM doktorlar)               AS doctors,
                   (SELECT count(*) FROM bolumler)           AS departments,
                   (SELECT count(*) FROM muayene_kayitlari)       AS records,
                   (SELECT count(*) FROM receteler)         AS prescriptions,
                   (SELECT count(*) FROM kullanicilar WHERE is_active) AS active_users
            """;

    private static final String APPOINTMENT_TOTALS = """
            SELECT count(*) AS total,
                   count(*) FILTER (WHERE a.appointment_date = fn_hospital_now()::date
                                      AND st.status_name <> :cancelled) AS today,
                   count(*) FILTER (WHERE st.status_name IN (:open)) AS pending,
                   count(*) FILTER (WHERE st.status_name IN (:open)
                                      AND a.appointment_date + a.appointment_time >= fn_hospital_now()) AS upcoming,
                   count(*) FILTER (WHERE st.status_name = :completed) AS completed,
                   count(*) FILTER (WHERE st.status_name = :cancelled) AS cancelled
            FROM randevular a
            INNER JOIN randevu_durumlari st ON st.status_id = a.status_id
            WHERE (CAST(:doctorId AS bigint) IS NULL OR a.doctor_id = :doctorId)
              AND (CAST(:patientId AS bigint) IS NULL OR a.patient_id = :patientId)
            """;

    private static final String DOCTOR_TOTALS = """
            SELECT (SELECT count(*) FROM (
                        SELECT patient_id FROM randevular WHERE doctor_id = :doctorId
                        UNION
                        SELECT patient_id FROM muayene_kayitlari WHERE doctor_id = :doctorId) own) AS patients,
                   (SELECT count(*) FROM muayene_kayitlari WHERE doctor_id = :doctorId) AS records,
                   (SELECT count(*) FROM muayene_kayitlari
                     WHERE doctor_id = :doctorId AND follow_up_required) AS follow_ups,
                   (SELECT count(*) FROM receteler WHERE doctor_id = :doctorId) AS prescriptions
            """;

    private static final String PATIENT_TOTALS = """
            SELECT (SELECT count(*) FROM muayene_kayitlari WHERE patient_id = :patientId) AS records,
                   (SELECT count(*) FROM tetkik_sonuclari r
                     INNER JOIN muayene_kayitlari m ON m.record_id = r.record_id
                     WHERE m.patient_id = :patientId) AS results,
                   (SELECT count(*) FROM receteler WHERE patient_id = :patientId) AS prescriptions
            """;

    /** Randevusu olmayan günler de sıfır değeriyle gelir. */
    private static final String DAILY_APPOINTMENTS = """
            SELECT day::date AS start_date, count(a.appointment_id) AS total
            FROM generate_series(fn_hospital_now()::date - 6, fn_hospital_now()::date + 7, interval '1 day') AS day
            LEFT JOIN (randevular a
                       INNER JOIN randevu_durumlari st
                               ON st.status_id = a.status_id AND st.status_name <> :cancelled)
                   ON a.appointment_date = day::date
                  AND (CAST(:doctorId AS bigint) IS NULL OR a.doctor_id = :doctorId)
            GROUP BY day
            ORDER BY day
            """;

    private static final String WEEKLY_APPOINTMENTS = """
            SELECT week::date AS start_date, count(a.appointment_id) AS total
            FROM generate_series(date_trunc('week', fn_hospital_now()) - interval '4 weeks',
                                 date_trunc('week', fn_hospital_now()) + interval '3 weeks',
                                 interval '1 week') AS week
            LEFT JOIN (randevular a
                       INNER JOIN randevu_durumlari st
                               ON st.status_id = a.status_id AND st.status_name <> :cancelled)
                   ON a.appointment_date >= week::date AND a.appointment_date < week::date + 7
            GROUP BY week
            ORDER BY week
            """;

    private static final String MONTHLY_PATIENTS = """
            SELECT month::date AS start_date, count(p.patient_id) AS total
            FROM generate_series(date_trunc('month', fn_hospital_now()) - interval '11 months',
                                 date_trunc('month', fn_hospital_now()), interval '1 month') AS month
            LEFT JOIN hastalar p ON p.created_at >= month AND p.created_at < month + interval '1 month'
            GROUP BY month
            ORDER BY month
            """;

    private static final String BUSIEST_DEPARTMENTS = """
            SELECT dep.department_name AS name, count(*) AS total
            FROM randevular a
            INNER JOIN randevu_durumlari st ON st.status_id = a.status_id
            INNER JOIN doktorlar d ON d.doctor_id = a.doctor_id
            INNER JOIN bolumler dep ON dep.department_id = d.department_id
            WHERE st.status_name <> :cancelled
            GROUP BY dep.department_id, dep.department_name
            ORDER BY total DESC, name
            LIMIT :limit
            """;

    private static final String BUSIEST_DOCTORS = """
            SELECT d.first_name || ' ' || d.last_name AS name, count(*) AS total
            FROM randevular a
            INNER JOIN randevu_durumlari st ON st.status_id = a.status_id
            INNER JOIN doktorlar d ON d.doctor_id = a.doctor_id
            WHERE st.status_name <> :cancelled
            GROUP BY d.doctor_id, d.first_name, d.last_name
            ORDER BY total DESC, name
            LIMIT :limit
            """;

    private static final String BY_STATUS = """
            SELECT st.status_name AS name, count(a.appointment_id) AS total
            FROM randevu_durumlari st
            LEFT JOIN randevular a ON a.status_id = st.status_id
                  AND (CAST(:doctorId AS bigint) IS NULL OR a.doctor_id = :doctorId)
            GROUP BY st.status_id, st.status_name
            ORDER BY st.status_id
            """;

    private static final String BY_PRIORITY = """
            SELECT pr.priority_name AS name, count(a.appointment_id) AS total
            FROM randevu_oncelikleri pr
            LEFT JOIN randevular a ON a.priority_id = pr.priority_id
            GROUP BY pr.priority_id, pr.priority_name, pr.priority_level
            ORDER BY pr.priority_level
            """;

    private final JdbcClient jdbcClient;

    public record HospitalTotals(long patients, long doctors, long departments, long records, long prescriptions,
                                 long activeUsers) {
    }

    /** pending sonuçlanmamış bütün randevular, upcoming bunlardan saati geçmemiş olanlardır. */
    public record AppointmentTotals(long total, long today, long pending, long upcoming, long completed,
                                    long cancelled) {
    }

    public record DoctorTotals(long patients, long records, long followUps, long prescriptions) {
    }

    public record PatientTotals(long records, long results, long prescriptions) {
    }

    /** Bir günün, haftanın veya ayın ilk günü ve kayıt sayısı. */
    public record PeriodCount(LocalDate startDate, long total) {
    }

    public record NamedCount(String name, long total) {
    }

    public HospitalTotals hospitalTotals() {
        return jdbcClient.sql(HOSPITAL_TOTALS).query(HospitalTotals.class).single();
    }

    public AppointmentTotals appointmentTotals(Long doctorId, Long patientId) {
        return jdbcClient.sql(APPOINTMENT_TOTALS)
                .param("cancelled", AppointmentState.CANCELLED.getStatusName())
                .param("completed", AppointmentState.COMPLETED.getStatusName())
                .param("open", AppointmentState.OPEN_NAMES)
                .param("doctorId", doctorId)
                .param("patientId", patientId)
                .query(AppointmentTotals.class).single();
    }

    public DoctorTotals doctorTotals(Long doctorId) {
        return jdbcClient.sql(DOCTOR_TOTALS).param("doctorId", doctorId).query(DoctorTotals.class).single();
    }

    public PatientTotals patientTotals(Long patientId) {
        return jdbcClient.sql(PATIENT_TOTALS).param("patientId", patientId).query(PatientTotals.class).single();
    }

    /** Son 6 gün, bugün ve gelecek 7 gün; iptaller sayılmaz. */
    public List<PeriodCount> dailyAppointments(Long doctorId) {
        return jdbcClient.sql(DAILY_APPOINTMENTS)
                .param("cancelled", AppointmentState.CANCELLED.getStatusName())
                .param("doctorId", doctorId)
                .query(PeriodCount.class).list();
    }

    /** Son 4 hafta, bu hafta ve gelecek 3 hafta; iptaller sayılmaz. */
    public List<PeriodCount> weeklyAppointments() {
        return jdbcClient.sql(WEEKLY_APPOINTMENTS)
                .param("cancelled", AppointmentState.CANCELLED.getStatusName())
                .query(PeriodCount.class).list();
    }

    /** Bu ay ve önceki 11 ay. */
    public List<PeriodCount> monthlyPatients() {
        return jdbcClient.sql(MONTHLY_PATIENTS).query(PeriodCount.class).list();
    }

    public List<NamedCount> busiestDepartments(int limit) {
        return busiest(BUSIEST_DEPARTMENTS, limit);
    }

    public List<NamedCount> busiestDoctors(int limit) {
        return busiest(BUSIEST_DOCTORS, limit);
    }

    public List<NamedCount> appointmentsByStatus(Long doctorId) {
        return jdbcClient.sql(BY_STATUS).param("doctorId", doctorId).query(NamedCount.class).list();
    }

    public List<NamedCount> appointmentsByPriority() {
        return jdbcClient.sql(BY_PRIORITY).query(NamedCount.class).list();
    }

    private List<NamedCount> busiest(String sql, int limit) {
        return jdbcClient.sql(sql)
                .param("cancelled", AppointmentState.CANCELLED.getStatusName())
                .param("limit", limit)
                .query(NamedCount.class).list();
    }
}
