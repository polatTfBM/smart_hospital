package com.polat.smarthospital.service;

import java.util.List;
import java.util.Map;

import com.polat.smarthospital.dto.DiagnosisForm;
import com.polat.smarthospital.dto.ListQuery;
import com.polat.smarthospital.dto.SearchText;
import com.polat.smarthospital.entity.Diagnosis;
import com.polat.smarthospital.exception.FieldConflictException;
import com.polat.smarthospital.exception.RecordInUseException;
import com.polat.smarthospital.exception.ResourceNotFoundException;
import com.polat.smarthospital.repository.DiagnosisRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/** Tanı kataloğunun iş kuralları. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DiagnosisService {

    private static final Map<String, String[]> SORTS = Map.of(
            "name", new String[] {"d.diagnosisCode"},
            "diagnosisName", new String[] {"d.diagnosisName", "d.diagnosisId"});

    private final DiagnosisRepository diagnosisRepository;

    public Page<Diagnosis> search(ListQuery query) {
        return diagnosisRepository.search(
                SearchText.toPattern(query.q()), query.filter(), query.toPageable(SORTS));
    }

    /** Kod veya ada göre arama; seçim kutusunda gösterilir. */
    public List<Diagnosis> findForSelection(String text) {
        return diagnosisRepository.findForSelection(SearchText.toPattern(text));
    }

    public Diagnosis get(Long id) {
        return diagnosisRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tanı bulunamadı."));
    }

    public DiagnosisForm getForm(Long id) {
        Diagnosis diagnosis = get(id);
        DiagnosisForm form = new DiagnosisForm();
        form.setDiagnosisCode(diagnosis.getDiagnosisCode());
        form.setDiagnosisName(diagnosis.getDiagnosisName());
        form.setDescription(diagnosis.getDescription());
        return form;
    }

    @Transactional
    public Long create(DiagnosisForm form) {
        checkUnique(diagnosisRepository.existsByDiagnosisCodeIgnoreCase(form.getDiagnosisCode().strip()));
        Diagnosis diagnosis = new Diagnosis();
        apply(form, diagnosis);
        return diagnosisRepository.saveAndFlush(diagnosis).getDiagnosisId();
    }

    @Transactional
    public void update(Long id, DiagnosisForm form) {
        Diagnosis diagnosis = get(id);
        checkUnique(diagnosisRepository.existsByDiagnosisCodeIgnoreCaseAndDiagnosisIdNot(
                form.getDiagnosisCode().strip(), id));
        apply(form, diagnosis);
        diagnosisRepository.saveAndFlush(diagnosis);
    }

    /** Tıbbi kayıtlarda kullanılan satır silinmez. */
    @Transactional
    public void delete(Long id) {
        Diagnosis diagnosis = get(id);
        if (diagnosisRepository.countUsages(id) > 0) {
            throw inUse();
        }
        try {
            diagnosisRepository.delete(diagnosis);
            diagnosisRepository.flush();
        } catch (DataIntegrityViolationException exception) {
            // Kontrolden sonra başka bir işlem bağlı kayıt eklemiş olabilir.
            throw inUse();
        }
    }

    private void checkUnique(boolean taken) {
        if (taken) {
            throw new FieldConflictException("diagnosisCode", "Bu kodla kayıtlı bir tanı var.");
        }
    }

    private void apply(DiagnosisForm form, Diagnosis diagnosis) {
        diagnosis.setDiagnosisCode(form.getDiagnosisCode().strip());
        diagnosis.setDiagnosisName(form.getDiagnosisName().strip());
        diagnosis.setDescription(StringUtils.hasText(form.getDescription()) ? form.getDescription().strip() : null);
    }

    private static RecordInUseException inUse() {
        return new RecordInUseException("Bu tanı silinemez. Muayenelerde kullanılmış; bağlı kayıtlar korunur.");
    }
}
