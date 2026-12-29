package com.polat.smarthospital.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import com.polat.smarthospital.dto.AppointmentForm;
import com.polat.smarthospital.dto.AppointmentQuery;
import com.polat.smarthospital.dto.AppointmentView;
import com.polat.smarthospital.dto.CalendarDay;
import com.polat.smarthospital.dto.DateLabels;
import com.polat.smarthospital.dto.SearchText;
import com.polat.smarthospital.entity.Appointment;
import com.polat.smarthospital.entity.AppointmentStatus;
import com.polat.smarthospital.enums.AppointmentState;
import com.polat.smarthospital.exception.FieldConflictException;
import com.polat.smarthospital.exception.RecordInUseException;
import com.polat.smarthospital.exception.ResourceNotFoundException;
import com.polat.smarthospital.repository.AppointmentPriorityRepository;
import com.polat.smarthospital.repository.AppointmentProcedureRepository;
import com.polat.smarthospital.repository.AppointmentRepository;
import com.polat.smarthospital.repository.AppointmentStatusRepository;
import com.polat.smarthospital.repository.AvailabilityRepository;
import com.polat.smarthospital.repository.DoctorRepository;
import com.polat.smarthospital.repository.MedicalRecordRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Randevuların iş kuralları.
 * Tarih, çalışma saati ve çakışma denetimini veritabanındaki trigger'lar yapar.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AppointmentService {

    private static final int PAGE_SIZE = 10;
    private static final int MAX_PAGE = 100_000;

    private final AppointmentRepository appointmentRepository;
    private final AppointmentProcedureRepository procedureRepository;
    private final AppointmentPriorityRepository priorityRepository;
    private final AppointmentStatusRepository statusRepository;
    private final AvailabilityRepository availabilityRepository;
    private final DoctorRepository doctorRepository;
    private final MedicalRecordRepository medicalRecordRepository;
    private final AccountLinkService accountLinkService;

    public Page<AppointmentView> search(AppointmentQuery query) {
        return search(query, null, query.getDoctorId());
    }

    /** Doktorun yalnızca kendi randevuları. */
    public Page<AppointmentView> searchForDoctor(Long userId, AppointmentQuery query) {
        return search(query, null, accountLinkService.requireDoctorId(userId));
    }

    /** Hastanın yalnızca kendi randevuları. */
    public Page<AppointmentView> searchForPatient(Long userId, AppointmentQuery query) {
        return search(query, accountLinkService.requirePatientId(userId), query.getDoctorId());
    }

    public AppointmentView getView(Long id) {
        return AppointmentView.from(find(id));
    }

    public AppointmentView getForDoctor(Long userId, Long id) {
        AppointmentView view = getView(id);
        requireOwner(view.doctorId(), accountLinkService.requireDoctorId(userId));
        return view;
    }

    public AppointmentView getForPatient(Long userId, Long id) {
        AppointmentView view = getView(id);
        requireOwner(view.patientId(), accountLinkService.requirePatientId(userId));
        return view;
    }

    public AppointmentForm getForm(Long id) {
        Appointment appointment = find(id);
        AppointmentForm form = new AppointmentForm();
        form.setPatientId(appointment.getPatient().getPatientId());
        form.setDoctorId(appointment.getDoctor().getDoctorId());
        form.setDate(appointment.getAppointmentDate());
        form.setTime(appointment.getAppointmentTime());
        form.setPriorityId(appointment.getPriority().getPriorityId());
        form.setStatusId(appointment.getStatus().getStatusId());
        form.setReason(appointment.getReason());
        return form;
    }

    /** Randevuyu veritabanındaki sp_create_appointment prosedürüyle oluşturur. */
    @Transactional
    public Long book(AppointmentForm form) {
        if (form.getPatientId() == null) {
            throw new FieldConflictException("patientId", "Hasta seçin.");
        }
        return procedureRepository.create(form.getPatientId(), form.getDoctorId(), form.getPriorityId(),
                form.getDate(), form.getTime(), form.getReason());
    }

    /** Hasta kendine randevu alır; formdan gelen hasta kimliği dikkate alınmaz. */
    @Transactional
    public Long bookForPatient(Long userId, AppointmentForm form) {
        form.setPatientId(accountLinkService.requirePatientId(userId));
        return book(form);
    }

    /** Açık randevunun doktorunu, zamanını, önceliğini ve onay durumunu değiştirir; hasta değişmez. */
    @Transactional
    public void update(Long id, AppointmentForm form) {
        Appointment appointment = appointmentRepository.findForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Randevu bulunamadı."));
        if (!AppointmentState.isOpen(appointment.getStatus().getStatusName())) {
            throw new FieldConflictException("statusId", "Tamamlanmış veya iptal edilmiş randevu değiştirilemez.");
        }
        AppointmentStatus status = form.getStatusId() == null ? appointment.getStatus()
                : statusRepository.findById(form.getStatusId())
                        .filter(candidate -> AppointmentState.isOpen(candidate.getStatusName()))
                        .orElseThrow(() -> new FieldConflictException("statusId", "Listeden bir durum seçin."));
        appointment.setStatus(status);
        appointment.setPriority(priorityRepository.findById(form.getPriorityId())
                .orElseThrow(() -> new FieldConflictException("priorityId", "Seçilen öncelik artık yok.")));
        appointment.setDoctor(doctorRepository.findById(form.getDoctorId())
                .filter(doctor -> doctor.getUser().isActive()
                        || doctor.getDoctorId().equals(appointment.getDoctor().getDoctorId()))
                .orElseThrow(() -> new FieldConflictException("doctorId", "Seçilen doktor artık yok.")));
        appointment.setAppointmentDate(form.getDate());
        appointment.setAppointmentTime(form.getTime());
        appointment.setReason(form.getReason() == null || form.getReason().isBlank() ? null : form.getReason().strip());
        appointmentRepository.saveAndFlush(appointment);
    }

    /** Randevuyu veritabanındaki sp_cancel_appointment prosedürüyle iptal eder. */
    @Transactional
    public void cancel(Long id) {
        find(id);
        procedureRepository.cancel(id);
    }

    @Transactional
    public void cancelForPatient(Long userId, Long id) {
        getForPatient(userId, id);
        procedureRepository.cancel(id);
    }

    /** Tıbbi geçmişi korumak için muayenesi yapılmış randevu silinmez. */
    @Transactional
    public void delete(Long id) {
        Appointment appointment = appointmentRepository.findForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Randevu bulunamadı."));
        if (medicalRecordRepository.findIdByAppointment(id).isPresent()) {
            throw new RecordInUseException("Bu randevu silinemez. Muayene kaydı var; tıbbi geçmiş korunur.");
        }
        appointmentRepository.delete(appointment);
        appointmentRepository.flush();
    }

    /** Verilen günün haftası; iptal edilen randevular gösterilmez. */
    public List<CalendarDay> getWeek(LocalDate day, Long doctorId) {
        LocalDate monday = day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate today = availabilityRepository.today();
        Map<LocalDate, List<AppointmentView>> byDate = appointmentRepository
                .findBetween(monday, monday.plusDays(6), doctorId, AppointmentState.CANCELLED.getStatusName())
                .stream().map(AppointmentView::from).collect(Collectors.groupingBy(AppointmentView::date));
        return IntStream.range(0, 7).mapToObj(monday::plusDays)
                .map(date -> new CalendarDay(date, DateLabels.withDay(date), date.equals(today),
                        byDate.getOrDefault(date, List.of())))
                .toList();
    }

    public List<CalendarDay> getWeekForDoctor(Long userId, LocalDate day) {
        return getWeek(day, accountLinkService.requireDoctorId(userId));
    }

    public LocalDate today() {
        return availabilityRepository.today();
    }

    private Page<AppointmentView> search(AppointmentQuery query, Long patientId, Long doctorId) {
        Sort sort = Sort.by(query.ascending() ? Sort.Direction.ASC : Sort.Direction.DESC,
                "appointmentDate", "appointmentTime", "appointmentId");
        int page = Math.clamp(query.getPage(), 0, MAX_PAGE);
        return appointmentRepository.search(SearchText.toPattern(query.getQ() == null ? "" : query.getQ()),
                        patientId, doctorId, query.getDepartmentId(), query.getPriorityId(), query.getStatusId(),
                        query.getDate(), PageRequest.of(page, PAGE_SIZE, sort))
                .map(AppointmentView::from);
    }

    private Appointment find(Long id) {
        return appointmentRepository.findDetailById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Randevu bulunamadı."));
    }

    private static void requireOwner(Long ownerId, Long currentId) {
        if (!ownerId.equals(currentId)) {
            throw new AccessDeniedException("Randevu başka bir kullanıcıya ait.");
        }
    }
}
