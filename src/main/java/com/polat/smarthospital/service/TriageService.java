package com.polat.smarthospital.service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.Period;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.polat.smarthospital.dto.AppointmentForm;
import com.polat.smarthospital.dto.DateLabels;
import com.polat.smarthospital.dto.TriageAssessment;
import com.polat.smarthospital.dto.TriageForm;
import com.polat.smarthospital.dto.TriageOutcome;
import com.polat.smarthospital.dto.TriageRequestView;
import com.polat.smarthospital.dto.TriageSuggestion;
import com.polat.smarthospital.entity.AppointmentPriority;
import com.polat.smarthospital.entity.Department;
import com.polat.smarthospital.entity.Doctor;
import com.polat.smarthospital.entity.Patient;
import com.polat.smarthospital.entity.TriageRequest;
import com.polat.smarthospital.enums.TriageStatus;
import com.polat.smarthospital.enums.TriageUrgency;
import com.polat.smarthospital.exception.FieldConflictException;
import com.polat.smarthospital.exception.ResourceNotFoundException;
import com.polat.smarthospital.repository.AppointmentPriorityRepository;
import com.polat.smarthospital.repository.AppointmentRepository;
import com.polat.smarthospital.repository.AvailabilityRepository;
import com.polat.smarthospital.repository.DepartmentRepository;
import com.polat.smarthospital.repository.DoctorRepository;
import com.polat.smarthospital.repository.PatientRepository;
import com.polat.smarthospital.repository.TriageRequestRepository;
import com.polat.smarthospital.repository.UserRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Hastanın şikâyetini yönlendirir: basit durumda doktor ve saat önerir, diğerlerini danışmanın listesine ekler.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TriageService {

    private static final int PAGE_SIZE = 10;
    private static final int MAX_PAGE = 100_000;

    /** Boş saat ararken bir doktor için bakılacak en fazla çalışma günü. */
    private static final int SEARCHED_DAYS = 10;
    private static final String PENDING = TriageStatus.PENDING.getDatabaseValue();

    private final SymptomAnalyzer symptomAnalyzer;
    private final AccountLinkService accountLinkService;
    private final AppointmentService appointmentService;
    private final TriageRequestRepository requestRepository;
    private final PatientRepository patientRepository;
    private final DepartmentRepository departmentRepository;
    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;
    private final AppointmentPriorityRepository priorityRepository;
    private final UserRepository userRepository;
    private final AvailabilityRepository availabilityRepository;

    /** Şikâyeti değerlendirir; doktor önerilemiyorsa başvuruyu danışmaya iletir. */
    @Transactional
    public TriageOutcome submit(Long userId, TriageForm form) {
        Patient patient = findPatient(userId);
        TriageAssessment assessment = symptomAnalyzer.analyze(form, ageOf(patient));
        Optional<Department> department = findDepartment(assessment.department());
        if (assessment.automatic()) {
            Optional<TriageSuggestion> suggestion = department.flatMap(found -> suggest(found, patient));
            if (suggestion.isPresent()) {
                return new TriageOutcome(assessment, suggestion.get());
            }
            assessment = new TriageAssessment(TriageUrgency.UNCERTAIN, assessment.condition(),
                    assessment.department(), assessment.symptoms(), "Önerilen bölümde boş randevu saati bulunamadı.");
        }
        forward(patient, form, assessment, department.orElse(null));
        return new TriageOutcome(assessment, null);
    }

    /** Hasta öneriyi uygun bulmazsa başvurusunu danışmaya iletir. */
    @Transactional
    public TriageOutcome forwardByChoice(Long userId, TriageForm form) {
        Patient patient = findPatient(userId);
        TriageAssessment found = symptomAnalyzer.analyze(form, ageOf(patient));
        TriageAssessment assessment = found.automatic()
                ? new TriageAssessment(TriageUrgency.UNCERTAIN, found.condition(), found.department(),
                        found.symptoms(), "Hasta önerilen randevu yerine danışmayı seçti.")
                : found;
        forward(patient, form, assessment, findDepartment(assessment.department()).orElse(null));
        return new TriageOutcome(assessment, null);
    }

    public List<TriageRequestView> getForPatient(Long userId) {
        return requestRepository.findLatestByPatient(accountLinkService.requirePatientId(userId)).stream()
                .map(TriageRequestView::from).toList();
    }

    /** Hasta kendi bekleyen başvurusunu geri çeker. */
    @Transactional
    public void withdraw(Long userId) {
        TriageRequest request = requestRepository
                .findForUpdateByPatient(accountLinkService.requirePatientId(userId), PENDING)
                .orElseThrow(TriageService::alreadyResolved);
        resolve(request, TriageStatus.CLOSED, userId, "Hasta başvurusunu geri çekti.");
    }

    public Page<TriageRequestView> search(String status, int page) {
        String filter = TriageStatus.databaseValues().contains(status) ? status : "";
        return requestRepository.search(filter, PageRequest.of(Math.clamp(page, 0, MAX_PAGE), PAGE_SIZE))
                .map(TriageRequestView::from);
    }

    public long countPending() {
        return requestRepository.countByStatus(PENDING);
    }

    public TriageRequestView getView(Long id) {
        return requestRepository.findDetailById(id).map(TriageRequestView::from)
                .orElseThrow(() -> new ResourceNotFoundException("Başvuru bulunamadı."));
    }

    /** Başvurudan açılacak randevunun formunu şikâyet ve öncelikle doldurur. */
    public AppointmentForm prepareAppointment(Long id) {
        TriageRequestView request = getView(id);
        AppointmentForm form = new AppointmentForm();
        form.setRequestId(id);
        form.setPatientId(request.patientId());
        String complaint = request.complaint();
        form.setReason(complaint.length() > AppointmentForm.MAX_REASON
                ? complaint.substring(0, AppointmentForm.MAX_REASON) : complaint);
        form.setPriorityId(findPriorityId(request.urgency().getPriorityName()));
        return form;
    }

    /** Randevuyu açar ve başvuruyu ona bağlar; biri başarısız olursa ikisi de geri alınır. */
    @Transactional
    public void route(Long id, AppointmentForm form, Long staffId) {
        TriageRequest request = findPending(id);
        // Formdan gelen hasta değil, başvurunun hastası kullanılır.
        form.setPatientId(request.getPatient().getPatientId());
        Long appointmentId = appointmentService.book(form);
        request.setAppointment(appointmentRepository.getReferenceById(appointmentId));
        resolve(request, TriageStatus.ROUTED, staffId, null);
    }

    @Transactional
    public void close(Long id, String note, Long staffId) {
        resolve(findPending(id), TriageStatus.CLOSED, staffId, note.strip());
    }

    /** Bekleyen başvuru varsa yeni şikâyeti ona ekler ve yüksek olan önceliği korur. */
    private void forward(Patient patient, TriageForm form, TriageAssessment assessment, Department department) {
        String complaint = form.getComplaint().strip();
        String evaluation = describe(assessment);
        TriageRequest request = requestRepository.findForUpdateByPatient(patient.getPatientId(), PENDING).orElse(null);
        TriageUrgency urgency = assessment.urgency();
        if (request == null) {
            request = new TriageRequest();
            request.setPatient(patient);
            request.setStatus(PENDING);
        } else {
            TriageUrgency previous = TriageUrgency.fromDatabase(request.getUrgency());
            urgency = previous.compareTo(urgency) < 0 ? previous : urgency;
            complaint = request.getComplaint() + "\n" + complaint;
            evaluation = request.getEvaluation() + "\n" + evaluation;
        }
        request.setComplaint(complaint);
        request.setEvaluation(evaluation);
        request.setSeverity(form.getSeverity());
        request.setDurationDays(form.getDurationDays());
        request.setUrgency(urgency.getDatabaseValue());
        if (department != null) {
            request.setSuggestedDepartment(department);
        }
        requestRepository.saveAndFlush(request);
    }

    /** Bölümdeki doktorlar arasında en yakın boş saati bulur. */
    private Optional<TriageSuggestion> suggest(Department department, Patient patient) {
        return doctorRepository.findActive(department.getDepartmentId()).stream()
                .map(doctor -> firstFreeSlot(doctor, department, patient))
                .filter(Objects::nonNull)
                .min(Comparator.comparing(TriageSuggestion::date).thenComparing(TriageSuggestion::time));
    }

    private TriageSuggestion firstFreeSlot(Doctor doctor, Department department, Patient patient) {
        for (LocalDate date : availabilityRepository.findWorkDates(doctor.getDoctorId()).stream()
                .limit(SEARCHED_DAYS).toList()) {
            List<LocalTime> slots = availabilityRepository.findFreeSlots(
                    doctor.getDoctorId(), patient.getPatientId(), date, null);
            if (!slots.isEmpty()) {
                return new TriageSuggestion(doctor.getDoctorId(), doctor.getFirstName() + " " + doctor.getLastName(),
                        doctor.getSpecialization(), department.getDepartmentId(), department.getDepartmentName(),
                        date, DateLabels.withDay(date), slots.getFirst(),
                        findPriorityId(TriageUrgency.UNCERTAIN.getPriorityName()));
            }
        }
        return null;
    }

    private void resolve(TriageRequest request, TriageStatus status, Long userId, String note) {
        request.setStatus(status.getDatabaseValue());
        request.setResolutionNote(note);
        request.setResolvedBy(userRepository.getReferenceById(userId));
        request.setResolvedAt(availabilityRepository.now());
        requestRepository.saveAndFlush(request);
    }

    private TriageRequest findPending(Long id) {
        TriageRequest request = requestRepository.findForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Başvuru bulunamadı."));
        if (!PENDING.equals(request.getStatus())) {
            throw alreadyResolved();
        }
        return request;
    }

    private Patient findPatient(Long userId) {
        return patientRepository.findById(accountLinkService.requirePatientId(userId)).orElseThrow();
    }

    private Optional<Department> findDepartment(String name) {
        return name == null ? Optional.empty() : departmentRepository.findByDepartmentName(name);
    }

    private Long findPriorityId(String name) {
        return priorityRepository.findAllByOrderByPriorityLevelAsc().stream()
                .filter(priority -> priority.getPriorityName().equals(name))
                .map(AppointmentPriority::getPriorityId).findFirst().orElse(null);
    }

    private int ageOf(Patient patient) {
        return Period.between(patient.getBirthDate(), availabilityRepository.today()).getYears();
    }

    private static String describe(TriageAssessment assessment) {
        StringBuilder text = new StringBuilder(assessment.reason());
        if (!assessment.symptoms().isEmpty()) {
            text.append(" Anlaşılan belirtiler: ").append(String.join(", ", assessment.symptoms())).append('.');
        }
        if (assessment.condition() != null) {
            text.append(" Olası durum: ").append(assessment.condition()).append('.');
        }
        return text.toString();
    }

    private static FieldConflictException alreadyResolved() {
        return new FieldConflictException("requestId", "Bu başvuru daha önce sonuçlandırılmış.");
    }
}
