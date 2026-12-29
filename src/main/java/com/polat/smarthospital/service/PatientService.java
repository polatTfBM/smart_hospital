package com.polat.smarthospital.service;

import java.util.Map;

import com.polat.smarthospital.dto.ListQuery;
import com.polat.smarthospital.dto.PatientForm;
import com.polat.smarthospital.dto.PatientView;
import com.polat.smarthospital.dto.SearchText;
import com.polat.smarthospital.entity.Patient;
import com.polat.smarthospital.exception.FieldConflictException;
import com.polat.smarthospital.exception.RecordInUseException;
import com.polat.smarthospital.exception.ResourceNotFoundException;
import com.polat.smarthospital.repository.PatientProcedureRepository;
import com.polat.smarthospital.repository.PatientRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/** Hasta kayıtlarının iş kuralları. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PatientService {

    private static final Map<String, String[]> SORTS = Map.of(
            "name", new String[] {"p.firstName", "p.lastName", "p.patientId"},
            "nationalId", new String[] {"p.nationalId"},
            "birthDate", new String[] {"p.birthDate", "p.patientId"},
            "gender", new String[] {"p.gender", "p.patientId"},
            "phone", new String[] {"p.phone", "p.patientId"});

    private final PatientRepository patientRepository;
    private final PatientProcedureRepository patientProcedureRepository;

    public Page<PatientView> search(ListQuery query) {
        return patientRepository
                .search(SearchText.toPattern(query.q()), query.filter(), query.toPageable(SORTS))
                .map(PatientView::from);
    }

    public PatientView getView(Long id) {
        return PatientView.from(find(id));
    }

    public PatientForm getForm(Long id) {
        Patient patient = find(id);
        PatientForm form = new PatientForm();
        form.setFirstName(patient.getFirstName());
        form.setLastName(patient.getLastName());
        form.setNationalId(patient.getNationalId());
        form.setBirthDate(patient.getBirthDate());
        form.setGender(patient.getGender());
        form.setPhone(patient.getPhone());
        form.setEmail(patient.getEmail());
        form.setAddress(patient.getAddress());
        return form;
    }

    /** Hastayı veritabanındaki sp_register_patient prosedürüyle kaydeder. */
    @Transactional
    public Long create(PatientForm form) {
        String email = emptyToNull(form.getEmail());
        checkUnique(patientRepository.existsByNationalId(form.getNationalId()),
                email != null && patientRepository.existsByEmail(email));
        Patient patient = new Patient();
        apply(form, patient);
        return patientProcedureRepository.register(patient);
    }

    @Transactional
    public void update(Long id, PatientForm form) {
        Patient patient = find(id);
        String email = emptyToNull(form.getEmail());
        checkUnique(patientRepository.existsByNationalIdAndPatientIdNot(form.getNationalId(), id),
                email != null && patientRepository.existsByEmailAndPatientIdNot(email, id));
        apply(form, patient);
        patientRepository.saveAndFlush(patient);
    }

    /** Tıbbi geçmişi korumak için bağlı kaydı olan hasta silinmez. */
    @Transactional
    public void delete(Long id) {
        Patient patient = find(id);
        if (patientRepository.countLinkedRecords(id) > 0) {
            throw inUse();
        }
        try {
            patientRepository.delete(patient);
            patientRepository.flush();
        } catch (DataIntegrityViolationException exception) {
            // Kontrolden sonra başka bir işlem bağlı kayıt eklemiş olabilir.
            throw inUse();
        }
    }

    private Patient find(Long id) {
        return patientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Hasta bulunamadı."));
    }

    private void checkUnique(boolean nationalIdTaken, boolean emailTaken) {
        if (nationalIdTaken) {
            throw new FieldConflictException("nationalId", "Bu T.C. kimlik numarasıyla kayıtlı bir hasta var.");
        }
        if (emailTaken) {
            throw new FieldConflictException("email", "Bu e-posta adresi başka bir hastada kayıtlı.");
        }
    }

    private void apply(PatientForm form, Patient patient) {
        patient.setFirstName(form.getFirstName().strip());
        patient.setLastName(form.getLastName().strip());
        patient.setNationalId(form.getNationalId());
        patient.setBirthDate(form.getBirthDate());
        patient.setGender(form.getGender());
        patient.setPhone(form.getPhone().strip());
        patient.setEmail(emptyToNull(form.getEmail()));
        patient.setAddress(emptyToNull(form.getAddress()));
    }

    private static String emptyToNull(String value) {
        return StringUtils.hasText(value) ? value.strip() : null;
    }

    private static RecordInUseException inUse() {
        return new RecordInUseException(
                "Bu hasta silinemez. Randevusu, muayene kaydı veya reçetesi var; bağlı kayıtlar korunur.");
    }
}
