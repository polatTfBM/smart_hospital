package com.polat.smarthospital.clinic;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import com.polat.smarthospital.dto.AppointmentForm;
import com.polat.smarthospital.dto.TriageForm;
import com.polat.smarthospital.dto.TriageOutcome;
import com.polat.smarthospital.dto.TriageRequestView;
import com.polat.smarthospital.entity.Department;
import com.polat.smarthospital.entity.Doctor;
import com.polat.smarthospital.entity.DoctorSchedule;
import com.polat.smarthospital.entity.Patient;
import com.polat.smarthospital.entity.User;
import com.polat.smarthospital.enums.RoleName;
import com.polat.smarthospital.enums.TriageUrgency;
import com.polat.smarthospital.exception.FieldConflictException;
import com.polat.smarthospital.repository.DepartmentRepository;
import com.polat.smarthospital.security.AuthenticatedUser;
import com.polat.smarthospital.service.AppointmentService;
import com.polat.smarthospital.service.PatientService;
import com.polat.smarthospital.service.TriageService;
import com.polat.smarthospital.service.UserAccountService;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** Şikâyet yönlendirme akışını gerçek PostgreSQL üzerinde dener; her test kendi işlemini geri alır. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TriageFlowTests {

    private static final String THROAT = "Boğazım ağrıyor, yutkunmakta zorlanıyorum";
    private static final String BASE = "/patient/triage";
    private static final String REQUESTS = "/appointments/requests";

    private final String tag = "zz" + UUID.randomUUID().toString().substring(0, 8);

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private TriageService triageService;
    @Autowired
    private AppointmentService appointmentService;
    @Autowired
    private UserAccountService userAccountService;
    @Autowired
    private DepartmentRepository departmentRepository;
    @Autowired
    private PatientService patientService;

    private Long doctorId;
    private Long patientId;
    private Long patientUserId;
    private Long otherUserId;
    private Long staffId;
    private LocalDate day;

    @BeforeEach
    void createPeople() {
        day = LocalDate.now().plusDays(3);
        Department department = departmentRepository.findByDepartmentName("Kulak Burun Boğaz").orElseGet(() -> {
            Department created = new Department();
            created.setDepartmentName("Kulak Burun Boğaz");
            return departmentRepository.save(created);
        });
        Doctor doctor = new Doctor();
        doctor.setDepartment(department);
        doctor.setUser(account("d", RoleName.DOCTOR));
        doctor.setFirstName("Deneme");
        doctor.setLastName(tag);
        doctor.setSpecialization("KBB");
        entityManager.persist(doctor);
        doctorId = doctor.getDoctorId();
        DoctorSchedule schedule = new DoctorSchedule();
        schedule.setDoctor(doctor);
        schedule.setWorkDate(day);
        schedule.setStartTime(LocalTime.of(9, 0));
        schedule.setEndTime(LocalTime.of(12, 0));
        schedule.setAvailable(true);
        entityManager.persist(schedule);
        User patientUser = account("p", RoleName.PATIENT);
        patientUserId = patientUser.getUserId();
        patientId = patient("99999999971", patientUser);
        User other = account("q", RoleName.PATIENT);
        otherUserId = other.getUserId();
        patient("99999999972", other);
        staffId = account("r", RoleName.RECEPTIONIST).getUserId();
        entityManager.flush();
    }

    @Test
    void simpleComplaintSuggestsDoctorAndPatientBooksIt() throws Exception {
        TriageOutcome outcome = triageService.submit(patientUserId, form(THROAT));
        assertThat(outcome.forwarded()).isFalse();
        assertThat(outcome.suggestion().departmentName()).isEqualTo("Kulak Burun Boğaz");
        assertThat(triageService.getForPatient(patientUserId)).isEmpty();

        mockMvc.perform(post(BASE).with(csrf()).with(patient()).param("complaint", THROAT)
                        .param("durationDays", "2").param("severity", "Hafif"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Bu bir tanı değildir")))
                .andExpect(content().string(containsString("Bu randevuyu onayla")));
        mockMvc.perform(post("/patient/appointments").with(csrf()).with(patient())
                        .param("doctorId", outcome.suggestion().doctorId().toString())
                        .param("date", outcome.suggestion().date().toString())
                        .param("time", outcome.suggestion().time().toString())
                        .param("priorityId", outcome.suggestion().priorityId().toString())
                        .param("reason", THROAT))
                .andExpect(redirectedUrl("/patient/appointments"));
        assertThat(countAppointments()).isEqualTo(1);
    }

    @Test
    void emergencyShowsWarningAndGoesToTopOfStaffList() throws Exception {
        mockMvc.perform(post(BASE).with(csrf()).with(patient()).param("complaint", "Göğsümde baskı var")
                        .param("durationDays", "0").param("severity", "Orta"))
                .andExpect(redirectedUrl(BASE));
        mockMvc.perform(get(BASE).with(patient())).andExpect(status().isOk())
                .andExpect(content().string(containsString("tel:112")));
        assertThat(countAppointments()).isZero();
        assertThat(triageService.search("Bekliyor", 0).getContent().getFirst().urgency())
                .isEqualTo(TriageUrgency.EMERGENCY);
    }

    @Test
    void newComplaintJoinsPendingRequestWithoutLoweringUrgency() {
        triageService.submit(patientUserId, form("Göğsümde baskı var"));
        triageService.submit(patientUserId, form("Kendimi garip hissediyorum"));
        List<TriageRequestView> requests = triageService.getForPatient(patientUserId);
        assertThat(requests).hasSize(1);
        assertThat(requests.getFirst().urgency()).isEqualTo(TriageUrgency.EMERGENCY);
        assertThat(requests.getFirst().complaint()).contains("baskı", "garip");
    }

    @Test
    void receptionistBooksAppointmentForRequest() throws Exception {
        Long requestId = pendingRequest();
        mockMvc.perform(get("/appointments/new").with(staff()).param("requestId", requestId.toString())
                        .param("doctorId", doctorId.toString()).param("date", day.toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Mememde sertlik var")))
                .andExpect(content().string(containsString("name=\"requestId\"")))
                .andExpect(content().string(containsString("Boş saatler")));
        AppointmentForm form = triageService.prepareAppointment(requestId);
        mockMvc.perform(post("/appointments").with(csrf()).with(staff()).param("requestId", requestId.toString())
                        .param("doctorId", doctorId.toString()).param("date", day.toString()).param("time", "10:00")
                        .param("priorityId", form.getPriorityId().toString()).param("reason", form.getReason()))
                .andExpect(redirectedUrl(REQUESTS));
        entityManager.clear();
        TriageRequestView resolved = triageService.getView(requestId);
        assertThat(resolved.status()).isEqualTo("Yönlendirildi");
        assertThat(appointmentService.getView(resolved.appointmentId()).patientId()).isEqualTo(patientId);
        assertThat(appointmentService.getView(resolved.appointmentId()).priorityName()).isEqualTo("Öncelikli");
        assertThatThrownBy(() -> triageService.route(requestId, form, staffId))
                .isInstanceOf(FieldConflictException.class);
        mockMvc.perform(get("/appointments/new").with(staff()).param("requestId", requestId.toString()))
                .andExpect(redirectedUrl(REQUESTS + "/" + requestId));
    }

    @Test
    void failedBookingLeavesRequestPending() throws Exception {
        Long requestId = pendingRequest();
        AppointmentForm form = triageService.prepareAppointment(requestId);
        mockMvc.perform(post("/appointments").with(csrf()).with(staff()).param("requestId", requestId.toString())
                        .param("doctorId", doctorId.toString()).param("date", day.toString())
                        .param("priorityId", form.getPriorityId().toString()))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Saat seçin.")));
        assertThat(triageService.getView(requestId).pending()).isTrue();
    }

    @Test
    void requestCanBeClosedWithNoteOrWithdrawn() throws Exception {
        Long requestId = pendingRequest();
        mockMvc.perform(post(REQUESTS + "/" + requestId + "/close").with(csrf()).with(staff()).param("note", " "));
        assertThat(triageService.getView(requestId).pending()).isTrue();
        mockMvc.perform(post(REQUESTS + "/" + requestId + "/close").with(csrf()).with(staff())
                .param("note", "Telefonla görüşüldü")).andExpect(redirectedUrl(REQUESTS + "/" + requestId));
        assertThat(triageService.getForPatient(patientUserId).getFirst().resolutionNote())
                .isEqualTo("Telefonla görüşüldü");

        assertThatThrownBy(() -> triageService.withdraw(patientUserId)).isInstanceOf(FieldConflictException.class);
        pendingRequest();
        triageService.withdraw(patientUserId);
        assertThat(triageService.getForPatient(patientUserId)).noneMatch(TriageRequestView::pending);
    }

    @Test
    void patientSeesOnlyOwnRequestsAndCannotOpenStaffScreens() throws Exception {
        Long requestId = pendingRequest();
        assertThat(triageService.getForPatient(otherUserId)).isEmpty();
        for (String path : List.of(REQUESTS, REQUESTS + "/" + requestId)) {
            mockMvc.perform(get(path).with(patient())).andExpect(status().isForbidden());
            mockMvc.perform(get(path).with(staff())).andExpect(status().isOk());
        }
        mockMvc.perform(get(BASE).with(staff())).andExpect(status().isForbidden());
        mockMvc.perform(get("/patient/appointments/new").with(patient()).param("requestId", requestId.toString()))
                .andExpect(status().isOk());
    }

    @Test
    void invalidComplaintIsNotSaved() throws Exception {
        mockMvc.perform(post(BASE).with(csrf()).with(patient()).param("complaint", "ağr"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Şikâyetinizi 5 ile 500 karakter arasında yazın.")))
                .andExpect(content().string(containsString("Şikâyetin süresini yazın.")));
        assertThat(triageService.getForPatient(patientUserId)).isEmpty();
    }

    @Test
    void patientWithOnlyRequestsCanBeDeleted() {
        pendingRequest();
        entityManager.clear();
        patientService.delete(patientId);
        assertThat(triageService.search("", 0).getContent()).noneMatch(item -> item.patientId().equals(patientId));
    }

    private Long pendingRequest() {
        triageService.submit(patientUserId, form("Mememde sertlik var"));
        return triageService.getForPatient(patientUserId).stream().filter(TriageRequestView::pending)
                .findFirst().orElseThrow().id();
    }

    private Long countAppointments() {
        return entityManager.createQuery("select count(a) from Appointment a where a.patient.patientId = :id", Long.class)
                .setParameter("id", patientId).getSingleResult();
    }

    private static TriageForm form(String complaint) {
        TriageForm form = new TriageForm();
        form.setComplaint(complaint);
        form.setDurationDays(2);
        form.setSeverity("Hafif");
        return form;
    }

    private User account(String suffix, RoleName role) {
        return userAccountService.createAccount(tag + suffix, tag + suffix + "@example.com", UUID.randomUUID().toString(),
                role);
    }

    private Long patient(String nationalId, User account) {
        Patient patient = new Patient();
        patient.setNationalId(nationalId);
        patient.setFirstName("Deneme");
        patient.setLastName(tag);
        patient.setBirthDate(LocalDate.of(1990, 1, 1));
        patient.setGender("Diğer");
        patient.setPhone("0500 000 00 00");
        patient.setUser(account);
        entityManager.persist(patient);
        return patient.getPatientId();
    }

    private org.springframework.test.web.servlet.request.RequestPostProcessor patient() {
        return user(new AuthenticatedUser(patientUserId, tag, "x", true, List.of(RoleName.PATIENT)));
    }

    private org.springframework.test.web.servlet.request.RequestPostProcessor staff() {
        return user(new AuthenticatedUser(staffId, tag + "r", "x", true, List.of(RoleName.RECEPTIONIST)));
    }
}
