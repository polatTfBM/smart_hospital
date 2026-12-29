package com.polat.smarthospital.service;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.polat.smarthospital.dto.BookingOptions;
import com.polat.smarthospital.dto.BookingSelection;
import com.polat.smarthospital.dto.DateLabels;
import com.polat.smarthospital.dto.SearchText;
import com.polat.smarthospital.dto.SelectOption;
import com.polat.smarthospital.entity.Doctor;
import com.polat.smarthospital.entity.Patient;
import com.polat.smarthospital.enums.AppointmentState;
import com.polat.smarthospital.repository.AppointmentPriorityRepository;
import com.polat.smarthospital.repository.AppointmentStatusRepository;
import com.polat.smarthospital.repository.AvailabilityRepository;
import com.polat.smarthospital.repository.DepartmentRepository;
import com.polat.smarthospital.repository.DoctorRepository;
import com.polat.smarthospital.repository.PatientRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/** Randevu ekranındaki adımların (hasta, bölüm, doktor, gün, saat) seçeneklerini hazırlar. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AppointmentBookingService {

    private static final int PATIENT_LIMIT = 20;

    private final PatientRepository patientRepository;
    private final DepartmentRepository departmentRepository;
    private final DoctorRepository doctorRepository;
    private final AppointmentPriorityRepository priorityRepository;
    private final AppointmentStatusRepository statusRepository;
    private final AvailabilityRepository availabilityRepository;

    /**
     * Seçenekleri hazırlar; birbiriyle uyuşmayan seçimleri (başka bölümün doktoru, çalışılmayan gün) temizler.
     *
     * @param appointmentId düzenlenen randevu, yeni randevuda null
     */
    public BookingOptions prepare(BookingSelection selection, Long appointmentId) {
        if (selection.getDepartmentId() == null && selection.getDoctorId() != null) {
            doctorRepository.findDetailById(selection.getDoctorId())
                    .ifPresent(doctor -> selection.setDepartmentId(doctor.getDepartment().getDepartmentId()));
        }
        List<Doctor> doctors = selection.getDepartmentId() == null
                ? List.of() : doctorRepository.findActive(selection.getDepartmentId());
        if (doctors.stream().noneMatch(doctor -> doctor.getDoctorId().equals(selection.getDoctorId()))) {
            selection.setDoctorId(null);
        }
        List<LocalDate> dates = selection.getDoctorId() == null
                ? List.of() : availabilityRepository.findWorkDates(selection.getDoctorId());
        if (selection.getDate() != null && !dates.contains(selection.getDate())) {
            selection.setDate(null);
        }
        List<LocalTime> times = selection.getDate() == null || selection.getPatientId() == null
                ? List.of()
                : availabilityRepository.findFreeSlots(
                        selection.getDoctorId(), selection.getPatientId(), selection.getDate(), appointmentId);

        return new BookingOptions(patients(selection),
                departmentRepository.findAllByOrderByDepartmentNameAsc().stream()
                        .map(department -> SelectOption.of(department.getDepartmentId(), department.getDepartmentName()))
                        .toList(),
                doctors.stream().map(doctor -> SelectOption.of(doctor.getDoctorId(), doctor.getFirstName() + " "
                        + doctor.getLastName() + ", " + doctor.getSpecialization())).toList(),
                dates.stream().map(date -> SelectOption.of(date, DateLabels.withDay(date))).toList(),
                times.stream().map(LocalTime::toString).toList(),
                priorities(), openStatuses(), availabilityRepository.slotMinutes());
    }

    public List<SelectOption> priorities() {
        return priorityRepository.findAllByOrderByPriorityLevelAsc().stream()
                .map(priority -> SelectOption.of(priority.getPriorityId(), priority.getPriorityName())).toList();
    }

    public List<SelectOption> statuses() {
        return statusRepository.findAllByOrderByStatusIdAsc().stream()
                .map(status -> SelectOption.of(status.getStatusId(), status.getStatusName())).toList();
    }

    /** Elle seçilebilen durumlar; tamamlandı ve iptal, muayene ile iptal işleminden gelir. */
    private List<SelectOption> openStatuses() {
        return statusRepository.findAllByOrderByStatusIdAsc().stream()
                .filter(status -> AppointmentState.isOpen(status.getStatusName()))
                .map(status -> SelectOption.of(status.getStatusId(), status.getStatusName())).toList();
    }

    /** Arama metnine uyan ilk hastalar; seçili hasta aramada çıkmasa da listede kalır. */
    private List<SelectOption> patients(BookingSelection selection) {
        List<Patient> patients = new ArrayList<>();
        if (selection.getPatientId() != null) {
            patientRepository.findById(selection.getPatientId()).ifPresentOrElse(
                    patients::add, () -> selection.setPatientId(null));
        }
        if (StringUtils.hasText(selection.getPatientSearch())) {
            patientRepository.search(SearchText.toPattern(selection.getPatientSearch()), "",
                            PageRequest.of(0, PATIENT_LIMIT, Sort.by("firstName", "lastName", "patientId")))
                    .stream()
                    .filter(patient -> !Objects.equals(patient.getPatientId(), selection.getPatientId()))
                    .forEach(patients::add);
        }
        return patients.stream().map(patient -> SelectOption.of(patient.getPatientId(),
                patient.getFirstName() + " " + patient.getLastName() + ", " + patient.getNationalId())).toList();
    }
}
