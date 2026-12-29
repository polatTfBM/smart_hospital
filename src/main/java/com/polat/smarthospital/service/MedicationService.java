package com.polat.smarthospital.service;

import java.util.List;
import java.util.Map;

import com.polat.smarthospital.dto.MedicationForm;
import com.polat.smarthospital.dto.ListQuery;
import com.polat.smarthospital.dto.SearchText;
import com.polat.smarthospital.entity.Medication;
import com.polat.smarthospital.exception.FieldConflictException;
import com.polat.smarthospital.exception.RecordInUseException;
import com.polat.smarthospital.exception.ResourceNotFoundException;
import com.polat.smarthospital.repository.MedicationRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/** İlaç kataloğunun iş kuralları. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MedicationService {

    private static final Map<String, String[]> SORTS = Map.of(
            "name", new String[] {"m.medicationName"},
            "activeIngredient", new String[] {"m.activeIngredient", "m.medicationId"},
            "dosageForm", new String[] {"m.dosageForm", "m.medicationId"});

    private final MedicationRepository medicationRepository;

    public Page<Medication> search(ListQuery query) {
        return medicationRepository.search(
                SearchText.toPattern(query.q()), query.filter(), query.toPageable(SORTS));
    }

    /** Seçim kutuları için bütün kayıtlar. */
    public List<Medication> findAll() {
        return medicationRepository.findAllByOrderByMedicationNameAsc();
    }

    public List<String> findFilterOptions() {
        return medicationRepository.findDistinctDosageForms();
    }

    public Medication get(Long id) {
        return medicationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("İlaç bulunamadı."));
    }

    public MedicationForm getForm(Long id) {
        Medication medication = get(id);
        MedicationForm form = new MedicationForm();
        form.setMedicationName(medication.getMedicationName());
        form.setActiveIngredient(medication.getActiveIngredient());
        form.setDosageForm(medication.getDosageForm());
        form.setDescription(medication.getDescription());
        return form;
    }

    @Transactional
    public Long create(MedicationForm form) {
        checkUnique(medicationRepository.existsByMedicationNameIgnoreCase(form.getMedicationName().strip()));
        Medication medication = new Medication();
        apply(form, medication);
        return medicationRepository.saveAndFlush(medication).getMedicationId();
    }

    @Transactional
    public void update(Long id, MedicationForm form) {
        Medication medication = get(id);
        checkUnique(medicationRepository.existsByMedicationNameIgnoreCaseAndMedicationIdNot(
                form.getMedicationName().strip(), id));
        apply(form, medication);
        medicationRepository.saveAndFlush(medication);
    }

    /** Tıbbi kayıtlarda kullanılan satır silinmez. */
    @Transactional
    public void delete(Long id) {
        Medication medication = get(id);
        if (medicationRepository.countUsages(id) > 0) {
            throw inUse();
        }
        try {
            medicationRepository.delete(medication);
            medicationRepository.flush();
        } catch (DataIntegrityViolationException exception) {
            // Kontrolden sonra başka bir işlem bağlı kayıt eklemiş olabilir.
            throw inUse();
        }
    }

    private void checkUnique(boolean taken) {
        if (taken) {
            throw new FieldConflictException("medicationName", "Bu adla kayıtlı bir ilaç var.");
        }
    }

    private void apply(MedicationForm form, Medication medication) {
        medication.setMedicationName(form.getMedicationName().strip());
        medication.setActiveIngredient(form.getActiveIngredient().strip());
        medication.setDosageForm(form.getDosageForm().strip());
        medication.setDescription(StringUtils.hasText(form.getDescription()) ? form.getDescription().strip() : null);
    }

    private static RecordInUseException inUse() {
        return new RecordInUseException("Bu ilaç silinemez. Reçetelerde kullanılmış; bağlı kayıtlar korunur.");
    }
}
