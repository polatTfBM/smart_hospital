package com.polat.smarthospital.service;

import java.util.List;
import java.util.Map;

import com.polat.smarthospital.dto.ExaminationForm;
import com.polat.smarthospital.dto.ListQuery;
import com.polat.smarthospital.dto.SearchText;
import com.polat.smarthospital.entity.Examination;
import com.polat.smarthospital.exception.FieldConflictException;
import com.polat.smarthospital.exception.RecordInUseException;
import com.polat.smarthospital.exception.ResourceNotFoundException;
import com.polat.smarthospital.repository.ExaminationRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/** Tetkik kataloğunun iş kuralları. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ExaminationService {

    private static final Map<String, String[]> SORTS = Map.of(
            "name", new String[] {"e.examinationName"},
            "examinationType", new String[] {"e.examinationType", "e.examinationId"});

    private final ExaminationRepository examinationRepository;

    public Page<Examination> search(ListQuery query) {
        return examinationRepository.search(
                SearchText.toPattern(query.q()), query.filter(), query.toPageable(SORTS));
    }

    /** Seçim kutuları için bütün kayıtlar. */
    public List<Examination> findAll() {
        return examinationRepository.findAllByOrderByExaminationNameAsc();
    }

    public List<String> findFilterOptions() {
        return examinationRepository.findDistinctExaminationTypes();
    }

    public Examination get(Long id) {
        return examinationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tetkik bulunamadı."));
    }

    public ExaminationForm getForm(Long id) {
        Examination examination = get(id);
        ExaminationForm form = new ExaminationForm();
        form.setExaminationName(examination.getExaminationName());
        form.setExaminationType(examination.getExaminationType());
        form.setDescription(examination.getDescription());
        return form;
    }

    @Transactional
    public Long create(ExaminationForm form) {
        checkUnique(examinationRepository.existsByExaminationNameIgnoreCase(form.getExaminationName().strip()));
        Examination examination = new Examination();
        apply(form, examination);
        return examinationRepository.saveAndFlush(examination).getExaminationId();
    }

    @Transactional
    public void update(Long id, ExaminationForm form) {
        Examination examination = get(id);
        checkUnique(examinationRepository.existsByExaminationNameIgnoreCaseAndExaminationIdNot(
                form.getExaminationName().strip(), id));
        apply(form, examination);
        examinationRepository.saveAndFlush(examination);
    }

    /** Tıbbi kayıtlarda kullanılan satır silinmez. */
    @Transactional
    public void delete(Long id) {
        Examination examination = get(id);
        if (examinationRepository.countUsages(id) > 0) {
            throw inUse();
        }
        try {
            examinationRepository.delete(examination);
            examinationRepository.flush();
        } catch (DataIntegrityViolationException exception) {
            // Kontrolden sonra başka bir işlem bağlı kayıt eklemiş olabilir.
            throw inUse();
        }
    }

    private void checkUnique(boolean taken) {
        if (taken) {
            throw new FieldConflictException("examinationName", "Bu adla kayıtlı bir tetkik var.");
        }
    }

    private void apply(ExaminationForm form, Examination examination) {
        examination.setExaminationName(form.getExaminationName().strip());
        examination.setExaminationType(form.getExaminationType().strip());
        examination.setDescription(StringUtils.hasText(form.getDescription()) ? form.getDescription().strip() : null);
    }

    private static RecordInUseException inUse() {
        return new RecordInUseException("Bu tetkik silinemez. Sonucu girilmiş; bağlı kayıtlar korunur.");
    }
}
