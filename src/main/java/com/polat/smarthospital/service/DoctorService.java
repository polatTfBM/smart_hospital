package com.polat.smarthospital.service;

import java.util.Map;

import com.polat.smarthospital.dto.DoctorCreateForm;
import com.polat.smarthospital.dto.DoctorForm;
import com.polat.smarthospital.dto.DoctorView;
import com.polat.smarthospital.dto.ListQuery;
import com.polat.smarthospital.dto.SearchText;
import com.polat.smarthospital.entity.Department;
import com.polat.smarthospital.entity.Doctor;
import com.polat.smarthospital.entity.User;
import com.polat.smarthospital.enums.RoleName;
import com.polat.smarthospital.exception.FieldConflictException;
import com.polat.smarthospital.exception.RecordInUseException;
import com.polat.smarthospital.exception.ResourceNotFoundException;
import com.polat.smarthospital.repository.DepartmentRepository;
import com.polat.smarthospital.repository.DoctorRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/** Doktor kayıtlarının iş kuralları. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DoctorService {

    private static final Map<String, String[]> SORTS = Map.of(
            "name", new String[] {"d.firstName", "d.lastName", "d.doctorId"},
            "department", new String[] {"dep.departmentName", "d.doctorId"},
            "specialization", new String[] {"d.specialization", "d.doctorId"},
            "phone", new String[] {"d.phone", "d.doctorId"},
            "username", new String[] {"u.username"});

    private final DoctorRepository doctorRepository;
    private final DepartmentRepository departmentRepository;
    private final UserAccountService userAccountService;

    public Page<DoctorView> search(ListQuery query) {
        return doctorRepository
                .search(SearchText.toPattern(query.q()), parseId(query.filter()), query.toPageable(SORTS))
                .map(DoctorView::from);
    }

    public DoctorView getView(Long id) {
        return DoctorView.from(find(id));
    }

    public DoctorForm getForm(Long id) {
        Doctor doctor = find(id);
        DoctorForm form = new DoctorForm();
        form.setFirstName(doctor.getFirstName());
        form.setLastName(doctor.getLastName());
        form.setDepartmentId(doctor.getDepartment().getDepartmentId());
        form.setSpecialization(doctor.getSpecialization());
        form.setPhone(doctor.getPhone());
        return form;
    }

    /** Giriş hesabı ile doktor kaydını tek işlemde oluşturur; biri başarısız olursa ikisi de geri alınır. */
    @Transactional
    public Long create(DoctorCreateForm form) {
        Doctor doctor = new Doctor();
        apply(form, doctor);
        User account = userAccountService.createAccount(form.getUsername().strip(), form.getEmail().strip(),
                form.getTemporaryPassword(), RoleName.DOCTOR);
        doctor.setUser(account);
        return doctorRepository.saveAndFlush(doctor).getDoctorId();
    }

    @Transactional
    public void update(Long id, DoctorForm form) {
        Doctor doctor = find(id);
        apply(form, doctor);
        doctorRepository.saveAndFlush(doctor);
    }

    /** Bağlı kaydı olmayan doktoru siler ve giriş hesabını pasifleştirir. */
    @Transactional
    public void delete(Long id) {
        Doctor doctor = find(id);
        if (doctorRepository.countLinkedRecords(id) > 0) {
            throw inUse();
        }
        try {
            doctor.getUser().setActive(false);
            doctorRepository.delete(doctor);
            doctorRepository.flush();
        } catch (DataIntegrityViolationException exception) {
            // Kontrolden sonra başka bir işlem bağlı kayıt eklemiş olabilir.
            throw inUse();
        }
    }

    private Doctor find(Long id) {
        return doctorRepository.findDetailById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Doktor bulunamadı."));
    }

    private void apply(DoctorForm form, Doctor doctor) {
        Department department = departmentRepository.findById(form.getDepartmentId())
                .orElseThrow(() -> new FieldConflictException("departmentId", "Seçilen bölüm artık yok."));
        doctor.setFirstName(form.getFirstName().strip());
        doctor.setLastName(form.getLastName().strip());
        doctor.setDepartment(department);
        doctor.setSpecialization(form.getSpecialization().strip());
        doctor.setPhone(StringUtils.hasText(form.getPhone()) ? form.getPhone().strip() : null);
    }

    /** Adresteki bölüm filtresi sayı değilse filtre uygulanmaz. */
    private static Long parseId(String value) {
        try {
            return value.isEmpty() ? null : Long.valueOf(value);
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private static RecordInUseException inUse() {
        return new RecordInUseException("Bu doktor silinemez. Randevusu, çalışma saati, muayene kaydı "
                + "veya reçetesi var; bağlı kayıtlar korunur.");
    }
}
