package com.polat.smarthospital.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import com.polat.smarthospital.dto.ListQuery;
import com.polat.smarthospital.dto.ScheduleForm;
import com.polat.smarthospital.dto.ScheduleView;
import com.polat.smarthospital.dto.SearchText;
import com.polat.smarthospital.dto.SelectOption;
import com.polat.smarthospital.entity.Appointment;
import com.polat.smarthospital.entity.Doctor;
import com.polat.smarthospital.entity.DoctorSchedule;
import com.polat.smarthospital.enums.AppointmentState;
import com.polat.smarthospital.exception.FieldConflictException;
import com.polat.smarthospital.exception.RecordInUseException;
import com.polat.smarthospital.exception.ResourceNotFoundException;
import com.polat.smarthospital.repository.AppointmentRepository;
import com.polat.smarthospital.repository.AvailabilityRepository;
import com.polat.smarthospital.repository.DoctorRepository;
import com.polat.smarthospital.repository.DoctorScheduleRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Doktor çalışma aralıklarının iş kuralları. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DoctorScheduleService {

    private static final Map<String, String[]> SORTS = Map.of(
            "name", new String[] {"d.firstName", "d.lastName", "s.workDate", "s.startTime"},
            "date", new String[] {"s.workDate", "s.startTime", "s.scheduleId"},
            "available", new String[] {"s.available", "s.workDate", "s.scheduleId"});

    private final DoctorScheduleRepository scheduleRepository;
    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;
    private final AvailabilityRepository availabilityRepository;

    public Page<ScheduleView> search(ListQuery query) {
        return scheduleRepository
                .search(SearchText.toPattern(query.q()), parseId(query.filter()), query.toPageable(SORTS))
                .map(ScheduleView::from);
    }

    /** Hesabı aktif doktorların seçim listesi. */
    public List<SelectOption> findDoctors() {
        return doctorRepository.findActive(null).stream()
                .map(doctor -> SelectOption.of(doctor.getDoctorId(), doctor.getFirstName() + " "
                        + doctor.getLastName() + ", " + doctor.getDepartment().getDepartmentName()))
                .toList();
    }

    public ScheduleView getView(Long id) {
        return ScheduleView.from(find(id));
    }

    public ScheduleForm getForm(Long id) {
        DoctorSchedule schedule = find(id);
        ScheduleForm form = new ScheduleForm();
        form.setDoctorId(schedule.getDoctor().getDoctorId());
        form.setWorkDate(schedule.getWorkDate());
        form.setStartTime(schedule.getStartTime());
        form.setEndTime(schedule.getEndTime());
        form.setAvailable(schedule.isAvailable());
        return form;
    }

    @Transactional
    public Long create(ScheduleForm form) {
        DoctorSchedule schedule = new DoctorSchedule();
        apply(form, schedule, null);
        return scheduleRepository.saveAndFlush(schedule).getScheduleId();
    }

    /** Aralığa bağlı açık randevular yeni saatlerin dışında kalacaksa değişikliği reddeder. */
    @Transactional
    public void update(Long id, ScheduleForm form) {
        DoctorSchedule schedule = find(id);
        if (openAppointments(id).stream().anyMatch(appointment -> !covers(form, appointment))) {
            throw new FieldConflictException("startTime", "Bu aralıkta açık randevu var ve değişiklikten sonra "
                    + "açıkta kalır. Önce randevuyu taşıyın veya iptal edin.");
        }
        apply(form, schedule, id);
        scheduleRepository.saveAndFlush(schedule);
    }

    @Transactional
    public void delete(Long id) {
        DoctorSchedule schedule = find(id);
        if (!openAppointments(id).isEmpty()) {
            throw new RecordInUseException("Bu çalışma aralığı silinemez. Açık randevusu var; "
                    + "önce randevuları taşıyın veya iptal edin.");
        }
        scheduleRepository.delete(schedule);
        scheduleRepository.flush();
    }

    private DoctorSchedule find(Long id) {
        return scheduleRepository.findDetailById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Çalışma aralığı bulunamadı."));
    }

    private List<Appointment> openAppointments(Long scheduleId) {
        return appointmentRepository.findBySchedule(scheduleId, AppointmentState.OPEN_NAMES);
    }

    private boolean covers(ScheduleForm form, Appointment appointment) {
        LocalDateTime start = appointment.getAppointmentDate().atTime(appointment.getAppointmentTime());
        LocalDateTime end = start.plusMinutes(availabilityRepository.slotMinutes());
        return form.isAvailable()
                && form.getDoctorId().equals(appointment.getDoctor().getDoctorId())
                && !start.isBefore(form.getWorkDate().atTime(form.getStartTime()))
                && !end.isAfter(form.getWorkDate().atTime(form.getEndTime()));
    }

    private void apply(ScheduleForm form, DoctorSchedule schedule, Long id) {
        if (!form.getEndTime().isAfter(form.getStartTime())) {
            throw new FieldConflictException("endTime", "Bitiş saati başlangıçtan sonra olmalıdır.");
        }
        if (scheduleRepository.countOverlaps(
                form.getDoctorId(), form.getWorkDate(), form.getStartTime(), form.getEndTime(), id) > 0) {
            throw new FieldConflictException("startTime", "Doktorun bu saatlerle çakışan başka bir çalışma aralığı var.");
        }
        Doctor doctor = doctorRepository.findById(form.getDoctorId())
                .orElseThrow(() -> new FieldConflictException("doctorId", "Seçilen doktor artık yok."));
        schedule.setDoctor(doctor);
        schedule.setWorkDate(form.getWorkDate());
        schedule.setStartTime(form.getStartTime());
        schedule.setEndTime(form.getEndTime());
        schedule.setAvailable(form.isAvailable());
    }

    /** Adresteki doktor filtresi sayı değilse filtre uygulanmaz. */
    private static Long parseId(String value) {
        try {
            return value.isEmpty() ? null : Long.valueOf(value);
        } catch (NumberFormatException exception) {
            return null;
        }
    }
}
