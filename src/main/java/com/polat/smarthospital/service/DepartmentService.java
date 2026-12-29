package com.polat.smarthospital.service;

import java.util.List;
import java.util.Map;

import com.polat.smarthospital.dto.DepartmentForm;
import com.polat.smarthospital.dto.DepartmentView;
import com.polat.smarthospital.dto.ListQuery;
import com.polat.smarthospital.dto.SearchText;
import com.polat.smarthospital.entity.Department;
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

/** Bölüm kayıtlarının iş kuralları. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DepartmentService {

    private static final Map<String, String[]> SORTS = Map.of(
            "name", new String[] {"d.departmentName"},
            "description", new String[] {"d.description", "d.departmentId"},
            "doctorCount", new String[] {"count(doc)", "d.departmentId"});

    private final DepartmentRepository departmentRepository;
    private final DoctorRepository doctorRepository;

    public Page<DepartmentView> search(ListQuery query) {
        return departmentRepository.search(
                SearchText.toPattern(query.q()), query.filter(), query.toPageable(SORTS));
    }

    /** Seçim kutuları için bütün bölümler. */
    public List<Department> findAll() {
        return departmentRepository.findAllByOrderByDepartmentNameAsc();
    }

    public DepartmentView getView(Long id) {
        Department department = find(id);
        return new DepartmentView(id, department.getDepartmentName(), department.getDescription(),
                doctorRepository.countByDepartment_DepartmentId(id));
    }

    public DepartmentForm getForm(Long id) {
        Department department = find(id);
        DepartmentForm form = new DepartmentForm();
        form.setDepartmentName(department.getDepartmentName());
        form.setDescription(department.getDescription());
        return form;
    }

    @Transactional
    public Long create(DepartmentForm form) {
        checkUnique(departmentRepository.existsByDepartmentNameIgnoreCase(form.getDepartmentName().strip()));
        Department department = new Department();
        apply(form, department);
        return departmentRepository.saveAndFlush(department).getDepartmentId();
    }

    @Transactional
    public void update(Long id, DepartmentForm form) {
        Department department = find(id);
        checkUnique(departmentRepository.existsByDepartmentNameIgnoreCaseAndDepartmentIdNot(
                form.getDepartmentName().strip(), id));
        apply(form, department);
        departmentRepository.saveAndFlush(department);
    }

    /** Doktoru olan bölüm silinmez. */
    @Transactional
    public void delete(Long id) {
        Department department = find(id);
        if (doctorRepository.countByDepartment_DepartmentId(id) > 0) {
            throw inUse();
        }
        try {
            departmentRepository.delete(department);
            departmentRepository.flush();
        } catch (DataIntegrityViolationException exception) {
            // Kontrolden sonra bölüme doktor eklenmiş olabilir.
            throw inUse();
        }
    }

    private Department find(Long id) {
        return departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Bölüm bulunamadı."));
    }

    private void checkUnique(boolean nameTaken) {
        if (nameTaken) {
            throw new FieldConflictException("departmentName", "Bu adla kayıtlı bir bölüm var.");
        }
    }

    private void apply(DepartmentForm form, Department department) {
        department.setDepartmentName(form.getDepartmentName().strip());
        department.setDescription(StringUtils.hasText(form.getDescription()) ? form.getDescription().strip() : null);
    }

    private static RecordInUseException inUse() {
        return new RecordInUseException("Bu bölüm silinemez. Bölüme bağlı doktor var; bağlı kayıtlar korunur.");
    }
}
