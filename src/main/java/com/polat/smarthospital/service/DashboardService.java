package com.polat.smarthospital.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

import com.polat.smarthospital.dto.AppointmentView;
import com.polat.smarthospital.dto.DashboardView;
import com.polat.smarthospital.dto.DashboardView.Action;
import com.polat.smarthospital.dto.DashboardView.Card;
import com.polat.smarthospital.dto.DashboardView.Chart;
import com.polat.smarthospital.dto.DashboardView.Point;
import com.polat.smarthospital.dto.DashboardView.Row;
import com.polat.smarthospital.dto.DashboardView.Section;
import com.polat.smarthospital.dto.ListQuery;
import com.polat.smarthospital.entity.AppointmentStatus;
import com.polat.smarthospital.enums.AppointmentState;
import com.polat.smarthospital.enums.TriageStatus;
import com.polat.smarthospital.repository.AppointmentRepository;
import com.polat.smarthospital.repository.AppointmentStatusRepository;
import com.polat.smarthospital.repository.AvailabilityRepository;
import com.polat.smarthospital.repository.DashboardRepository;
import com.polat.smarthospital.repository.DashboardRepository.AppointmentTotals;
import com.polat.smarthospital.repository.DashboardRepository.DoctorTotals;
import com.polat.smarthospital.repository.DashboardRepository.HospitalTotals;
import com.polat.smarthospital.repository.DashboardRepository.NamedCount;
import com.polat.smarthospital.repository.DashboardRepository.PatientTotals;
import com.polat.smarthospital.repository.DashboardRepository.PeriodCount;
import com.polat.smarthospital.repository.PatientRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Limit;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Rollerin ana sayfa özetini hazırlar.
 * Doktor ve hastanın kimliği adresten değil oturumdaki hesaptan bulunur; böylece yalnızca kendi kayıtları gelir.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardService {

    private static final int LIST_SIZE = 5;
    private static final int CHART_ROWS = 8;
    private static final Locale TURKISH = Locale.forLanguageTag("tr");
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd.MM", TURKISH);
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMM yyyy", TURKISH);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy", TURKISH);
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm", TURKISH);
    /** Liste ilk açılışta yalnızca bekleyen başvuruları gösterir. */
    private static final String PENDING_REQUESTS = "/appointments/requests";
    private static final ListQuery NEWEST = new ListQuery("", "", "date", "desc", 0);

    private final DashboardRepository dashboardRepository;
    private final AppointmentRepository appointmentRepository;
    private final AppointmentStatusRepository statusRepository;
    private final AvailabilityRepository availabilityRepository;
    private final PatientRepository patientRepository;
    private final AccountLinkService accountLinkService;
    private final MedicalRecordService medicalRecordService;
    private final PrescriptionService prescriptionService;
    private final TriageService triageService;

    public DashboardView getForAdmin() {
        HospitalTotals hospital = dashboardRepository.hospitalTotals();
        AppointmentTotals appointments = dashboardRepository.appointmentTotals(null, null);
        return new DashboardView(
                staffActions(),
                List.of(
                        todayCard(appointments, "/appointments/calendar"),
                        pendingCard(appointments),
                        statusCard("Tamamlanan randevular", appointments.completed(), "circle-check",
                                AppointmentState.COMPLETED),
                        statusCard("İptal edilen randevular", appointments.cancelled(), "x",
                                AppointmentState.CANCELLED),
                        new Card("Toplam randevu", appointments.total(), null, "calendar-days", "/appointments"),
                        new Card("Toplam hasta", hospital.patients(), null, "users", "/patients"),
                        new Card("Toplam doktor", hospital.doctors(), null, "stethoscope", "/doctors"),
                        new Card("Toplam bölüm", hospital.departments(), null, "building-2", "/departments"),
                        new Card("Toplam muayene", hospital.records(), null, "clipboard-list", null),
                        new Card("Toplam reçete", hospital.prescriptions(), null, "pill", null),
                        new Card("Aktif kullanıcı", hospital.activeUsers(), null, "circle-user",
                                "/admin/users?status=active"),
                        triageCard()),
                List.of(staffUpcoming(), recentPatients()),
                List.of(
                        dailyChart(null),
                        weeklyChart(),
                        new Chart("Aylık hasta kayıtları", "Son 12 ay", "Ay", "Hasta", false,
                                periods(dashboardRepository.monthlyPatients(), MONTH::format)),
                        statusChart(null),
                        priorityChart(),
                        departmentChart(),
                        new Chart("Doktorlara göre randevular", "En yoğun " + CHART_ROWS + " doktor, iptaller hariç",
                                "Doktor", "Randevu", true, names(dashboardRepository.busiestDoctors(CHART_ROWS)))));
    }

    /** Resepsiyonist tıbbi kayıt, reçete ve kullanıcı sayılarını görmez. */
    public DashboardView getForReceptionist() {
        HospitalTotals hospital = dashboardRepository.hospitalTotals();
        AppointmentTotals appointments = dashboardRepository.appointmentTotals(null, null);
        return new DashboardView(
                staffActions(),
                List.of(
                        todayCard(appointments, "/appointments/calendar"),
                        pendingCard(appointments),
                        triageCard(),
                        statusCard("İptal edilen randevular", appointments.cancelled(), "x",
                                AppointmentState.CANCELLED),
                        new Card("Toplam hasta", hospital.patients(), null, "users", "/patients"),
                        new Card("Toplam doktor", hospital.doctors(), null, "stethoscope", "/doctors"),
                        new Card("Toplam bölüm", hospital.departments(), null, "building-2", "/departments")),
                List.of(staffUpcoming(), pendingRequests(), recentPatients()),
                List.of(dailyChart(null), weeklyChart(), priorityChart(), departmentChart()));
    }

    public DashboardView getForDoctor(Long userId) {
        Long doctorId = accountLinkService.requireDoctorId(userId);
        DoctorTotals own = dashboardRepository.doctorTotals(doctorId);
        AppointmentTotals appointments = dashboardRepository.appointmentTotals(doctorId, null);
        return new DashboardView(
                List.of(new Action("Takvimim", "/doctor/appointments/calendar", "calendar-days", true)),
                List.of(
                        todayCard(appointments, "/doctor/appointments/calendar"),
                        pendingCard(appointments),
                        new Card("Hastalarım", own.patients(), null, "users", "/doctor/patients"),
                        new Card("Muayenelerim", own.records(), null, "clipboard-list", "/doctor/records"),
                        new Card("Takip gerektiren muayeneler", own.followUps(), null, "circle-alert",
                                "/doctor/records?filter=" + MedicalRecordService.FOLLOW_UP),
                        new Card("Reçetelerim", own.prescriptions(), null, "pill", "/doctor/prescriptions")),
                List.of(
                        new Section("Yaklaşan randevular", "/doctor/appointments", "Yaklaşan randevunuz yok.",
                                upcoming(doctorId, null, "/doctor/appointments/", AppointmentView::patientName)),
                        new Section("Takip gerektiren hastalar",
                                "/doctor/records?filter=" + MedicalRecordService.FOLLOW_UP,
                                "Takip gerektiren hastanız yok.",
                                medicalRecordService.searchForDoctor(userId,
                                                new ListQuery("", MedicalRecordService.FOLLOW_UP, "date", "desc", 0))
                                        .stream().limit(LIST_SIZE)
                                        .map(item -> new Row(item.patientName(),
                                                "Muayene: " + DATE.format(item.examinationDate()), null, null,
                                                "/doctor/records/" + item.id()))
                                        .toList())),
                List.of(dailyChart(doctorId), statusChart(doctorId)));
    }

    public DashboardView getForPatient(Long userId) {
        Long patientId = accountLinkService.requirePatientId(userId);
        PatientTotals own = dashboardRepository.patientTotals(patientId);
        AppointmentTotals appointments = dashboardRepository.appointmentTotals(null, patientId);
        return new DashboardView(
                List.of(new Action("Randevu al", "/patient/appointments/new", "plus", true),
                        new Action("Şikâyetimi yaz", "/patient/triage", "stethoscope", false)),
                List.of(
                        new Card("Yaklaşan randevularım", appointments.upcoming(), null, "calendar-days", null),
                        new Card("Muayenelerim", own.records(), null, "clipboard-list", "/patient/records"),
                        new Card("Tetkik sonuçlarım", own.results(), null, "flask-conical", "/patient/results"),
                        new Card("Reçetelerim", own.prescriptions(), null, "pill", "/patient/prescriptions")),
                List.of(
                        new Section("Yaklaşan randevularım", "/patient/appointments", "Yaklaşan randevunuz yok.",
                                upcoming(null, patientId, "/patient/appointments/",
                                        item -> item.doctorName() + ", " + item.departmentName())),
                        new Section("Son reçetelerim", "/patient/prescriptions", "Reçeteniz yok.",
                                prescriptionService.searchForPatient(userId, NEWEST).stream().limit(LIST_SIZE)
                                        .map(item -> new Row(DATE.format(item.date()),
                                                item.doctorName() + ", " + item.itemCount() + " ilaç", null, null,
                                                "/patient/prescriptions/" + item.id()))
                                        .toList()),
                        new Section("Son muayenelerim", "/patient/records", "Muayene kaydınız yok.",
                                medicalRecordService.searchForPatient(userId, NEWEST).stream().limit(LIST_SIZE)
                                        .map(item -> new Row(DATE.format(item.examinationDate()),
                                                item.doctorName() + ", " + item.departmentName(), null, null,
                                                "/patient/records/" + item.id()))
                                        .toList()),
                        new Section("Son tetkik sonuçlarım", "/patient/results", "Tetkik sonucunuz yok.",
                                medicalRecordService.searchResultsForPatient(userId, NEWEST).stream().limit(LIST_SIZE)
                                        .map(item -> new Row(item.examinationName(),
                                                item.resultValue() + ", " + DATE.format(item.resultDate()), null, null,
                                                "/patient/records/" + item.recordId()))
                                        .toList())),
                List.of());
    }

    private static List<Action> staffActions() {
        return List.of(new Action("Yeni randevu", "/appointments/new", "plus", true),
                new Action("Yeni hasta", "/patients/new", "plus", false));
    }

    private static Card todayCard(AppointmentTotals totals, String calendarUrl) {
        return new Card("Bugünkü randevular", totals.today(), "İptaller hariç", "clock", calendarUrl);
    }

    private static Card pendingCard(AppointmentTotals totals) {
        return new Card("Bekleyen randevular", totals.pending(), "Planlandı veya onaylandı", "calendar-days", null);
    }

    /** Durumun kimliği veritabanından bulunur; koda yazılmaz. */
    private Card statusCard(String label, long value, String icon, AppointmentState state) {
        String url = statusRepository.findAll().stream()
                .filter(status -> state.getStatusName().equals(status.getStatusName()))
                .map(AppointmentStatus::getStatusId).findFirst()
                .map(id -> "/appointments?statusId=" + id).orElse(null);
        return new Card(label, value, null, icon, url);
    }

    private Card triageCard() {
        return new Card("Bekleyen başvurular", triageService.countPending(), "Şikâyet başvuruları", "circle-alert",
                PENDING_REQUESTS);
    }

    private Section staffUpcoming() {
        return new Section("Yaklaşan randevular", "/appointments", "Yaklaşan randevu yok.",
                upcoming(null, null, "/appointments/", item -> item.patientName() + ", doktor " + item.doctorName()));
    }

    private List<Row> upcoming(Long doctorId, Long patientId, String detailPath,
                               Function<AppointmentView, String> detail) {
        LocalDateTime now = availabilityRepository.now();
        return appointmentRepository.findUpcoming(now.toLocalDate(), now.toLocalTime(), doctorId, patientId,
                        AppointmentState.OPEN_NAMES, Limit.of(LIST_SIZE))
                .stream().map(AppointmentView::from)
                .map(item -> new Row(item.dateLabel() + ", " + item.time(), detail.apply(item), item.statusName(),
                        item.statusClass(), detailPath + item.id()))
                .toList();
    }

    private Section recentPatients() {
        Sort newest = Sort.by(Sort.Direction.DESC, "createdAt", "patientId");
        return new Section("Son kaydedilen hastalar", "/patients", "Henüz hasta kaydı yok.",
                patientRepository.findAll(PageRequest.of(0, LIST_SIZE, newest)).stream()
                        .map(patient -> new Row(patient.getFirstName() + " " + patient.getLastName(),
                                "Kayıt: " + DATE_TIME.format(patient.getCreatedAt()), null, null,
                                "/patients/" + patient.getPatientId()))
                        .toList());
    }

    private Section pendingRequests() {
        return new Section("Bekleyen şikâyet başvuruları", PENDING_REQUESTS, "Bekleyen başvuru yok.",
                triageService.search(TriageStatus.PENDING.getDatabaseValue(), 0).stream().limit(LIST_SIZE)
                        .map(item -> new Row(item.patientName(), "Başvuru: " + DATE_TIME.format(item.createdAt()),
                                item.urgency().getDatabaseValue(), item.urgencyClass(),
                                "/appointments/requests/" + item.id()))
                        .toList());
    }

    private Chart dailyChart(Long doctorId) {
        LocalDate today = availabilityRepository.today();
        return new Chart("Günlük randevular", "Son 6 gün, bugün ve gelecek 7 gün; iptaller hariç", "Gün", "Randevu",
                false, periods(dashboardRepository.dailyAppointments(doctorId),
                        day -> day.equals(today) ? "Bugün" : DAY.format(day)));
    }

    private Chart weeklyChart() {
        return new Chart("Haftalık randevular", "Son 4 hafta, bu hafta ve gelecek 3 hafta; iptaller hariç", "Hafta",
                "Randevu", false, periods(dashboardRepository.weeklyAppointments(),
                        monday -> DAY.format(monday) + "-" + DAY.format(monday.plusDays(6))));
    }

    private Chart statusChart(Long doctorId) {
        return new Chart("Randevu durumları", "Bütün randevular", "Durum", "Randevu", true,
                names(dashboardRepository.appointmentsByStatus(doctorId)));
    }

    private Chart priorityChart() {
        return new Chart("Randevu öncelikleri", "Bütün randevular", "Öncelik", "Randevu", true,
                names(dashboardRepository.appointmentsByPriority()));
    }

    private Chart departmentChart() {
        return new Chart("Bölümlere göre randevular", "En yoğun " + CHART_ROWS + " bölüm, iptaller hariç", "Bölüm",
                "Randevu", true, names(dashboardRepository.busiestDepartments(CHART_ROWS)));
    }

    private static List<Point> periods(List<PeriodCount> counts, Function<LocalDate, String> label) {
        return counts.stream().map(count -> new Point(label.apply(count.startDate()), count.total())).toList();
    }

    private static List<Point> names(List<NamedCount> counts) {
        return counts.stream().map(count -> new Point(count.name(), count.total())).toList();
    }
}
