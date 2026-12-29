package com.polat.smarthospital.clinic;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.polat.smarthospital.dto.AppointmentForm;
import com.polat.smarthospital.dto.DashboardView;
import com.polat.smarthospital.dto.DepartmentForm;
import com.polat.smarthospital.dto.DiagnosisForm;
import com.polat.smarthospital.dto.DoctorCreateForm;
import com.polat.smarthospital.dto.ExaminationForm;
import com.polat.smarthospital.dto.ExaminationResultForm;
import com.polat.smarthospital.dto.ListQuery;
import com.polat.smarthospital.dto.MedicalRecordForm;
import com.polat.smarthospital.dto.MedicationForm;
import com.polat.smarthospital.dto.MedicationLogForm;
import com.polat.smarthospital.dto.PatientForm;
import com.polat.smarthospital.dto.PrescriptionDetail;
import com.polat.smarthospital.dto.PrescriptionForm;
import com.polat.smarthospital.dto.PrescriptionItemForm;
import com.polat.smarthospital.dto.RecordDiagnosisForm;
import com.polat.smarthospital.dto.ScheduleForm;
import com.polat.smarthospital.entity.User;
import com.polat.smarthospital.enums.RoleName;
import com.polat.smarthospital.exception.AccountNotLinkedException;
import com.polat.smarthospital.exception.DatabaseRuleMessage;
import com.polat.smarthospital.exception.FieldConflictException;
import com.polat.smarthospital.exception.RecordInUseException;
import com.polat.smarthospital.repository.AvailabilityRepository;
import com.polat.smarthospital.repository.DoctorRepository;
import com.polat.smarthospital.repository.PatientRepository;
import com.polat.smarthospital.security.AuthenticatedUser;
import com.polat.smarthospital.service.AppointmentBookingService;
import com.polat.smarthospital.service.AppointmentService;
import com.polat.smarthospital.service.DashboardService;
import com.polat.smarthospital.service.DepartmentService;
import com.polat.smarthospital.service.DiagnosisService;
import com.polat.smarthospital.service.DoctorScheduleService;
import com.polat.smarthospital.service.DoctorService;
import com.polat.smarthospital.service.ExaminationService;
import com.polat.smarthospital.service.MedicalRecordService;
import com.polat.smarthospital.service.MedicationService;
import com.polat.smarthospital.service.PatientService;
import com.polat.smarthospital.service.PrescriptionService;
import com.polat.smarthospital.service.UserAccountService;

import jakarta.persistence.EntityManager;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * Randevu, muayene ve reçete akışını prosedür ve trigger'larla birlikte gerçek PostgreSQL üzerinde dener.
 * Her test kendi işlemini geri aldığı için veritabanında kayıt bırakmaz.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ClinicFlowTests {

    private static final LocalTime NINE = LocalTime.of(9, 0);

    private final String tag = "zz" + UUID.randomUUID().toString().substring(0, 8);
    private final LocalDate day = LocalDate.now().plusDays(400);

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private AppointmentService appointmentService;
    @Autowired
    private DashboardService dashboardService;
    @Autowired
    private AppointmentBookingService bookingService;
    @Autowired
    private AvailabilityRepository availabilityRepository;
    @Autowired
    private MedicalRecordService recordService;
    @Autowired
    private PrescriptionService prescriptionService;
    @Autowired
    private DoctorScheduleService scheduleService;
    @Autowired
    private DepartmentService departmentService;
    @Autowired
    private DoctorService doctorService;
    @Autowired
    private PatientService patientService;
    @Autowired
    private MedicationService medicationService;
    @Autowired
    private DiagnosisService diagnosisService;
    @Autowired
    private ExaminationService examinationService;
    @Autowired
    private UserAccountService userAccountService;
    @Autowired
    private DoctorRepository doctorRepository;
    @Autowired
    private PatientRepository patientRepository;

    private Long doctorId;
    private Long doctorUserId;
    private Long otherDoctorUserId;
    private Long patientId;
    private Long patientUserId;
    private Long otherPatientId;
    private Long otherPatientUserId;
    private Long scheduleId;

    @BeforeEach
    void createPeople() {
        DepartmentForm department = new DepartmentForm();
        department.setDepartmentName(tag);
        Long departmentId = departmentService.create(department);
        doctorId = createDoctor(departmentId, "a");
        Long otherDoctorId = createDoctor(departmentId, "b");
        doctorUserId = doctorRepository.findById(doctorId).orElseThrow().getUser().getUserId();
        otherDoctorUserId = doctorRepository.findById(otherDoctorId).orElseThrow().getUser().getUserId();
        patientId = createPatient("99999999981");
        patientUserId = linkAccount(patientId, "p1");
        otherPatientId = createPatient("99999999982");
        otherPatientUserId = linkAccount(otherPatientId, "p2");
        scheduleId = createSchedule(NINE, LocalTime.of(10, 30));
    }

    @Test
    void bookedSlotIsNotOfferedAndCancelFreesIt() {
        assertThat(freeSlots(otherPatientId)).containsExactly(NINE, LocalTime.of(9, 30), LocalTime.of(10, 0));

        Long id = appointmentService.book(appointment(patientId, NINE));
        assertThat(appointmentService.getView(id).statusName()).isEqualTo("Planlandı");
        assertThat(freeSlots(otherPatientId)).doesNotContain(NINE);

        appointmentService.cancel(id);
        entityManager.clear();
        assertThat(appointmentService.getView(id).statusName()).isEqualTo("İptal Edildi");
        assertThat(freeSlots(otherPatientId)).contains(NINE);
    }

    @Test
    void conflictMessageComesFromTrigger() {
        appointmentService.book(appointment(patientId, NINE));
        assertRule(() -> appointmentService.book(appointment(otherPatientId, NINE)),
                "Doktorun bu saatte başka bir randevusu var.");
    }

    @Test
    void timeOutsideScheduleIsRejected() {
        assertRule(() -> appointmentService.book(appointment(patientId, LocalTime.of(15, 0))),
                "Doktor " + java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy").format(day)
                        + " tarihinde saat 15:00 için müsait değil.");
    }

    @Test
    void pastDateIsRejected() {
        AppointmentForm form = appointment(patientId, NINE);
        form.setDate(LocalDate.now().minusDays(1));
        assertRule(() -> appointmentService.book(form), "Geçmiş bir tarihe randevu oluşturulamaz.");
    }

    @Test
    void appointmentCanBeMovedAndConfirmed() {
        Long id = appointmentService.book(appointment(patientId, NINE));
        AppointmentForm form = appointmentService.getForm(id);
        form.setTime(LocalTime.of(10, 0));
        form.setStatusId(statusId("Onaylandı"));
        appointmentService.update(id, form);
        entityManager.clear();
        assertThat(appointmentService.getView(id).time()).isEqualTo(LocalTime.of(10, 0));
        assertThat(appointmentService.getView(id).statusName()).isEqualTo("Onaylandı");

        form.setStatusId(statusId("Tamamlandı"));
        assertThatThrownBy(() -> appointmentService.update(id, form)).isInstanceOf(FieldConflictException.class);
    }

    @Test
    void scheduleWithOpenAppointmentIsProtected() {
        appointmentService.book(appointment(patientId, NINE));
        entityManager.clear();
        assertThatThrownBy(() -> scheduleService.delete(scheduleId)).isInstanceOf(RecordInUseException.class);
        ScheduleForm form = scheduleService.getForm(scheduleId);
        form.setStartTime(LocalTime.of(9, 30));
        assertThatThrownBy(() -> scheduleService.update(scheduleId, form)).isInstanceOf(FieldConflictException.class);
        assertThatThrownBy(() -> createSchedule(LocalTime.of(10, 0), LocalTime.of(11, 0)))
                .isInstanceOf(FieldConflictException.class);
    }

    @Test
    void examinationAndPrescriptionFlow() {
        Long appointmentId = appointmentService.book(appointment(patientId, NINE));
        Long recordId = recordService.create(doctorUserId, appointmentId, record());
        entityManager.clear();
        assertThat(appointmentService.getView(appointmentId).statusName()).isEqualTo("Tamamlandı");
        assertThatThrownBy(() -> appointmentService.delete(appointmentId)).isInstanceOf(RecordInUseException.class);

        addDiagnosis(recordId, tag + "1");
        addDiagnosis(recordId, tag + "2");
        addResult(recordId);
        Long prescriptionId = prescriptionService.create(doctorUserId, recordId, prescription(2));
        entityManager.clear();

        assertThat(recordService.getForDoctor(doctorUserId, recordId).diagnoses()).hasSize(2);
        assertThat(recordService.getForPatient(patientUserId, recordId).results()).hasSize(1);
        assertThat(recordService.searchForDoctor(doctorUserId, new ListQuery(null, "follow-up", null, null, null)))
                .hasSize(1);

        PrescriptionDetail detail = prescriptionService.getForPatient(patientUserId, prescriptionId);
        assertThat(detail.items()).hasSize(2).allSatisfy(item -> {
            assertThat(item.dosage()).isEqualTo("1 \"tablet\"");
            assertThat(item.durationDays()).isEqualTo((short) 7);
            assertThat(item.instructions()).isEqualTo("Tok karnına");
        });
        MedicationLogForm log = new MedicationLogForm();
        log.setItemId(detail.items().getFirst().id());
        log.setStatus("Alındı");
        prescriptionService.logUsage(patientUserId, prescriptionId, log);
        assertThat(prescriptionService.getForDoctor(doctorUserId, prescriptionId).logs()).hasSize(1);
    }

    @Test
    void secondExaminationOfSameAppointmentIsRejected() {
        Long appointmentId = appointmentService.book(appointment(patientId, NINE));
        recordService.create(doctorUserId, appointmentId, record());
        assertRule(() -> recordService.create(doctorUserId, appointmentId, record()),
                "Bu randevu için muayene kaydı zaten var.");
    }

    @Test
    void otherDoctorAndPatientAreDenied() {
        Long appointmentId = appointmentService.book(appointment(patientId, NINE));
        Long recordId = recordService.create(doctorUserId, appointmentId, record());
        Long prescriptionId = prescriptionService.create(doctorUserId, recordId, prescription(1));

        assertDenied(() -> appointmentService.getForDoctor(otherDoctorUserId, appointmentId));
        assertDenied(() -> recordService.create(otherDoctorUserId, appointmentId, record()));
        assertDenied(() -> recordService.getForDoctor(otherDoctorUserId, recordId));
        assertDenied(() -> recordService.update(otherDoctorUserId, recordId, record()));
        assertDenied(() -> recordService.getPatientOfDoctor(otherDoctorUserId, patientId));
        assertDenied(() -> prescriptionService.create(otherDoctorUserId, recordId, prescription(1)));
        assertDenied(() -> prescriptionService.getForDoctor(otherDoctorUserId, prescriptionId));
        assertDenied(() -> appointmentService.getForPatient(otherPatientUserId, appointmentId));
        assertDenied(() -> appointmentService.cancelForPatient(otherPatientUserId, appointmentId));
        assertDenied(() -> recordService.getForPatient(otherPatientUserId, recordId));
        assertDenied(() -> prescriptionService.getForPatient(otherPatientUserId, prescriptionId));
        assertThat(recordService.searchForPatient(otherPatientUserId, new ListQuery(null, null, null, null, null)))
                .isEmpty();
    }

    @Test
    void patientCannotBookForSomeoneElse() {
        AppointmentForm form = appointment(patientId, NINE);
        Long id = appointmentService.bookForPatient(otherPatientUserId, form);
        assertThat(appointmentService.getView(id).patientId()).isEqualTo(otherPatientId);
    }

    @Test
    void everyPageRendersForItsRole() throws Exception {
        Long appointmentId = appointmentService.book(appointment(patientId, NINE));
        Long recordId = recordService.create(doctorUserId, appointmentId, record());
        addDiagnosis(recordId, tag);
        addResult(recordId);
        Long prescriptionId = prescriptionService.create(doctorUserId, recordId, prescription(1));
        Long openId = appointmentService.book(appointment(patientId, LocalTime.of(10, 0)));
        entityManager.clear();

        AuthenticatedUser admin = principal(1L, RoleName.ADMIN);
        for (String path : List.of("/appointments", "/appointments?q=%C5%9F&date=" + day, "/appointments/new",
                "/appointments/new?patientSearch=" + tag + "&patientId=" + patientId + "&doctorId=" + doctorId
                        + "&date=" + day,
                "/appointments/" + openId, "/appointments/" + openId + "/edit", "/appointments/calendar?day=" + day,
                "/admin/schedules", "/admin/schedules/new", "/admin/schedules/" + scheduleId,
                "/admin/schedules/" + scheduleId + "/edit", "/admin/medications", "/admin/medications/new",
                "/admin/diagnoses?filter=used", "/admin/diagnoses/new", "/admin/examinations",
                "/admin/examinations/new")) {
            assertPage(path, admin, 200);
        }
        AuthenticatedUser doctor = principal(doctorUserId, RoleName.DOCTOR);
        for (String path : List.of("/doctor/appointments", "/doctor/appointments/calendar?day=" + day,
                "/doctor/appointments/" + openId, "/doctor/appointments/" + openId + "/record", "/doctor/records",
                "/doctor/records/" + recordId + "?diagnosisQuery=" + tag, "/doctor/records/" + recordId + "/edit",
                "/doctor/records/" + recordId + "/prescriptions/new", "/doctor/patients",
                "/doctor/patients/" + patientId, "/doctor/prescriptions", "/doctor/prescriptions/" + prescriptionId)) {
            assertPage(path, doctor, 200);
        }
        AuthenticatedUser patient = principal(patientUserId, RoleName.PATIENT);
        for (String path : List.of("/patient/appointments", "/patient/appointments/" + openId,
                "/patient/appointments/new?doctorId=" + doctorId + "&date=" + day, "/patient/records",
                "/patient/records/" + recordId, "/patient/results", "/patient/prescriptions",
                "/patient/prescriptions/" + prescriptionId)) {
            assertPage(path, patient, 200);
        }
        assertPage("/patient/records/" + recordId, principal(otherPatientUserId, RoleName.PATIENT), 403);
        assertPage("/doctor/records/" + recordId, principal(otherDoctorUserId, RoleName.DOCTOR), 403);
        assertPage("/appointments", doctor, 403);
        assertPage("/admin/medications", principal(1L, RoleName.RECEPTIONIST), 403);
    }

    @Test
    void unlinkedAccountGetsExplanation() throws Exception {
        mockMvc.perform(get("/patient/records").with(user(principal(-1L, RoleName.PATIENT))))
                .andExpect(status().isForbidden())
                .andExpect(content().string(containsString("Hesabınız bir hasta kaydına bağlı değil.")));
    }

    @Test
    void emptyPrescriptionIsNotSaved() throws Exception {
        Long appointmentId = appointmentService.book(appointment(patientId, NINE));
        Long recordId = recordService.create(doctorUserId, appointmentId, record());
        createMedication(tag);
        mockMvc.perform(post("/doctor/records/" + recordId + "/prescriptions").with(csrf())
                        .with(user(principal(doctorUserId, RoleName.DOCTOR))).param("items[0].dosage", ""))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("İlaç seçin.")))
                .andExpect(content().string(containsString("Doz zorunludur.")));
    }

    @Test
    void dashboardsShowOnlyOwnRecords() {
        Long completed = appointmentService.book(appointment(patientId, NINE));
        Long recordId = recordService.create(doctorUserId, completed, record());
        prescriptionService.create(doctorUserId, recordId, prescription(1));
        addResult(recordId);
        appointmentService.book(appointment(patientId, LocalTime.of(9, 30)));
        appointmentService.cancel(appointmentService.book(appointment(patientId, LocalTime.of(10, 0))));
        entityManager.flush();
        entityManager.clear();

        DashboardView doctor = dashboardService.getForDoctor(doctorUserId);
        assertThat(cards(doctor)).containsEntry("Bekleyen randevular", 1L).containsEntry("Hastalarım", 1L)
                .containsEntry("Muayenelerim", 1L).containsEntry("Takip gerektiren muayeneler", 1L)
                .containsEntry("Reçetelerim", 1L);
        assertThat(doctor.sections()).allSatisfy(section -> assertThat(section.rows()).hasSize(1));
        assertThat(doctor.charts().getLast().points()).extracting(DashboardView.Point::value)
                .containsExactlyInAnyOrder(1L, 0L, 1L, 1L);

        DashboardView patient = dashboardService.getForPatient(patientUserId);
        assertThat(cards(patient)).containsEntry("Yaklaşan randevularım", 1L).containsEntry("Muayenelerim", 1L)
                .containsEntry("Tetkik sonuçlarım", 1L).containsEntry("Reçetelerim", 1L);
        assertThat(patient.sections()).allSatisfy(section -> assertThat(section.rows()).hasSize(1));

        for (DashboardView other : List.of(dashboardService.getForDoctor(otherDoctorUserId),
                dashboardService.getForPatient(otherPatientUserId))) {
            assertThat(cards(other).values()).containsOnly(0L);
            assertThat(other.sections()).allSatisfy(section -> assertThat(section.rows()).isEmpty());
            assertThat(other.charts()).noneMatch(DashboardView.Chart::hasData);
        }
        assertThatThrownBy(() -> dashboardService.getForDoctor(patientUserId))
                .isInstanceOf(AccountNotLinkedException.class);
        assertThatThrownBy(() -> dashboardService.getForPatient(doctorUserId))
                .isInstanceOf(AccountNotLinkedException.class);
    }

    @Test
    void staffDashboardCountsFollowTheDatabase() {
        Map<String, Long> before = cards(dashboardService.getForAdmin());
        Long completed = appointmentService.book(appointment(patientId, NINE));
        recordService.create(doctorUserId, completed, record());
        appointmentService.cancel(appointmentService.book(appointment(patientId, LocalTime.of(10, 0))));
        entityManager.flush();
        entityManager.clear();

        Map<String, Long> after = cards(dashboardService.getForAdmin());
        assertThat(after.get("Toplam randevu")).isEqualTo(before.get("Toplam randevu") + 2);
        assertThat(after.get("Tamamlanan randevular")).isEqualTo(before.get("Tamamlanan randevular") + 1);
        assertThat(after.get("İptal edilen randevular")).isEqualTo(before.get("İptal edilen randevular") + 1);
        assertThat(after.get("Bekleyen randevular")).isEqualTo(before.get("Bekleyen randevular"));
        assertThat(after.get("Toplam muayene")).isEqualTo(before.get("Toplam muayene") + 1);
        assertThat(cards(dashboardService.getForReceptionist()))
                .doesNotContainKeys("Toplam muayene", "Toplam reçete", "Aktif kullanıcı");
    }

    @Test
    void everyDashboardLinkOpens() throws Exception {
        Long completed = appointmentService.book(appointment(patientId, NINE));
        Long recordId = recordService.create(doctorUserId, completed, record());
        prescriptionService.create(doctorUserId, recordId, prescription(1));
        addResult(recordId);
        appointmentService.book(appointment(patientId, LocalTime.of(9, 30)));
        entityManager.flush();
        entityManager.clear();

        assertDashboardLinks(dashboardService.getForAdmin(), principal(1L, RoleName.ADMIN));
        assertDashboardLinks(dashboardService.getForReceptionist(), principal(1L, RoleName.RECEPTIONIST));
        assertDashboardLinks(dashboardService.getForDoctor(doctorUserId), principal(doctorUserId, RoleName.DOCTOR));
        assertDashboardLinks(dashboardService.getForPatient(patientUserId),
                principal(patientUserId, RoleName.PATIENT));
    }

    private void assertDashboardLinks(DashboardView dashboard, AuthenticatedUser principal) throws Exception {
        List<String> urls = Stream.of(
                        dashboard.actions().stream().map(DashboardView.Action::url),
                        dashboard.cards().stream().map(DashboardView.Card::url).filter(Objects::nonNull),
                        dashboard.sections().stream().map(DashboardView.Section::url),
                        dashboard.sections().stream().flatMap(section -> section.rows().stream())
                                .map(DashboardView.Row::url))
                .flatMap(Function.identity()).distinct().toList();
        assertThat(urls).isNotEmpty();
        for (String url : urls) {
            assertPage(url, principal, 200);
        }
    }

    private static Map<String, Long> cards(DashboardView dashboard) {
        return dashboard.cards().stream()
                .collect(Collectors.toMap(DashboardView.Card::label, DashboardView.Card::value));
    }

    private void assertPage(String path, AuthenticatedUser principal, int expected) throws Exception {
        int actual = mockMvc.perform(get(java.net.URI.create(path)).with(user(principal)))
                .andReturn().getResponse().getStatus();
        assertThat(actual).as(path).isEqualTo(expected);
    }

    private void assertRule(ThrowingCallable action, String message) {
        assertThatThrownBy(action).satisfies(
                exception -> assertThat(DatabaseRuleMessage.find(exception)).contains(message));
    }

    private void assertDenied(ThrowingCallable action) {
        assertThatThrownBy(action).isInstanceOf(AccessDeniedException.class);
    }

    private AuthenticatedUser principal(Long userId, RoleName role) {
        return new AuthenticatedUser(userId, "deneme", "ozet", true, List.of(role));
    }

    private List<LocalTime> freeSlots(Long forPatient) {
        return availabilityRepository.findFreeSlots(doctorId, forPatient, day, null);
    }

    private Long statusId(String name) {
        return bookingService.statuses().stream().filter(option -> option.label().equals(name))
                .map(option -> Long.valueOf(option.value())).findFirst().orElseThrow();
    }

    private AppointmentForm appointment(Long forPatient, LocalTime time) {
        AppointmentForm form = new AppointmentForm();
        form.setPatientId(forPatient);
        form.setDoctorId(doctorId);
        form.setDate(day);
        form.setTime(time);
        form.setPriorityId(Long.valueOf(bookingService.priorities().getFirst().value()));
        form.setReason("Deneme");
        return form;
    }

    private MedicalRecordForm record() {
        MedicalRecordForm form = new MedicalRecordForm();
        form.setSymptoms("Deneme şikayeti");
        form.setFollowUpRequired(true);
        return form;
    }

    private PrescriptionForm prescription(int itemCount) {
        PrescriptionForm form = new PrescriptionForm();
        for (int index = 0; index < itemCount; index++) {
            PrescriptionItemForm item = new PrescriptionItemForm();
            item.setMedicationId(createMedication(tag + index));
            item.setDosage("1 \"tablet\"");
            item.setFrequency("Günde 2 kez");
            item.setDurationDays(7);
            item.setInstructions("Tok karnına");
            form.getItems().add(item);
        }
        return form;
    }

    private Long createMedication(String name) {
        MedicationForm form = new MedicationForm();
        form.setMedicationName(name + UUID.randomUUID());
        form.setActiveIngredient("Deneme");
        form.setDosageForm("Tablet");
        return medicationService.create(form);
    }

    private void addDiagnosis(Long recordId, String code) {
        DiagnosisForm diagnosis = new DiagnosisForm();
        diagnosis.setDiagnosisCode(code);
        diagnosis.setDiagnosisName("Deneme tanısı");
        RecordDiagnosisForm form = new RecordDiagnosisForm();
        form.setDiagnosisId(diagnosisService.create(diagnosis));
        recordService.addDiagnosis(doctorUserId, recordId, form);
    }

    private void addResult(Long recordId) {
        ExaminationForm examination = new ExaminationForm();
        examination.setExaminationName(tag);
        examination.setExaminationType("Kan");
        ExaminationResultForm form = new ExaminationResultForm();
        form.setExaminationId(examinationService.create(examination));
        form.setResultValue("12");
        recordService.addResult(doctorUserId, recordId, form);
    }

    private Long createSchedule(LocalTime start, LocalTime end) {
        ScheduleForm form = new ScheduleForm();
        form.setDoctorId(doctorId);
        form.setWorkDate(day);
        form.setStartTime(start);
        form.setEndTime(end);
        return scheduleService.create(form);
    }

    private Long createDoctor(Long departmentId, String suffix) {
        DoctorCreateForm form = new DoctorCreateForm();
        form.setFirstName(tag);
        form.setLastName("Doktor");
        form.setDepartmentId(departmentId);
        form.setSpecialization("Deneme");
        form.setUsername(tag + suffix);
        form.setEmail(tag + suffix + "@example.com");
        form.setTemporaryPassword(UUID.randomUUID().toString());
        return doctorService.create(form);
    }

    private Long createPatient(String nationalId) {
        PatientForm form = new PatientForm();
        form.setFirstName(tag);
        form.setLastName("Hasta");
        form.setNationalId(nationalId);
        form.setBirthDate(LocalDate.of(1990, 1, 1));
        form.setGender("Diğer");
        form.setPhone("0500 000 00 00");
        return patientService.create(form);
    }

    private Long linkAccount(Long forPatient, String suffix) {
        User account = userAccountService.createAccount(tag + suffix, tag + suffix + "@example.com",
                UUID.randomUUID().toString(), RoleName.PATIENT);
        patientRepository.findById(forPatient).orElseThrow().setUser(account);
        patientRepository.flush();
        return account.getUserId();
    }
}
