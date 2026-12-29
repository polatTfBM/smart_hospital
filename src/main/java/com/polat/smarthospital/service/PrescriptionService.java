package com.polat.smarthospital.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.polat.smarthospital.dto.ListQuery;
import com.polat.smarthospital.dto.MedicationLogForm;
import com.polat.smarthospital.dto.PrescriptionDetail;
import com.polat.smarthospital.dto.PrescriptionForm;
import com.polat.smarthospital.dto.PrescriptionItemForm;
import com.polat.smarthospital.dto.PrescriptionRow;
import com.polat.smarthospital.dto.SearchText;
import com.polat.smarthospital.entity.Doctor;
import com.polat.smarthospital.entity.Medication;
import com.polat.smarthospital.entity.MedicationAdministrationLog;
import com.polat.smarthospital.entity.Patient;
import com.polat.smarthospital.entity.Prescription;
import com.polat.smarthospital.entity.PrescriptionItem;
import com.polat.smarthospital.exception.ResourceNotFoundException;
import com.polat.smarthospital.repository.MedicalProcedureRepository;
import com.polat.smarthospital.repository.MedicationAdministrationLogRepository;
import com.polat.smarthospital.repository.PrescriptionItemRepository;
import com.polat.smarthospital.repository.PrescriptionRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import tools.jackson.databind.json.JsonMapper;

/**
 * Reçetelerin iş kuralları; doktor ve hasta yalnızca kendi reçetelerine erişir.
 * Doz ve talimatlar doktorun girdiği gibi saklanır, sistem öneri üretmez.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PrescriptionService {

    private static final Map<String, String[]> SORTS = Map.of(
            "name", new String[] {"p.firstName", "p.lastName", "r.prescriptionId"},
            "doctor", new String[] {"d.firstName", "d.lastName", "r.prescriptionId"},
            "date", new String[] {"r.prescriptionDate", "r.prescriptionId"});

    private final PrescriptionRepository prescriptionRepository;
    private final PrescriptionItemRepository itemRepository;
    private final MedicationAdministrationLogRepository logRepository;
    private final MedicalProcedureRepository procedureRepository;
    private final MedicalRecordService medicalRecordService;
    private final AccountLinkService accountLinkService;
    private final JsonMapper jsonMapper;

    public Page<PrescriptionRow> searchForDoctor(Long userId, ListQuery query) {
        return prescriptionRepository.search(SearchText.toPattern(query.q()),
                accountLinkService.requireDoctorId(userId), null, query.toPageable(SORTS));
    }

    public Page<PrescriptionRow> searchForPatient(Long userId, ListQuery query) {
        return prescriptionRepository.search(SearchText.toPattern(query.q()),
                null, accountLinkService.requirePatientId(userId), query.toPageable(SORTS));
    }

    public PrescriptionDetail getForDoctor(Long userId, Long id) {
        Prescription prescription = find(id);
        requireOwner(prescription.getDoctor().getDoctorId(), accountLinkService.requireDoctorId(userId));
        return toDetail(prescription);
    }

    public PrescriptionDetail getForPatient(Long userId, Long id) {
        return toDetail(findOfPatient(userId, id));
    }

    /** Reçeteyi bütün ilaçlarıyla sp_create_prescription prosedürüyle tek işlemde oluşturur. */
    @Transactional
    public Long create(Long userId, Long recordId, PrescriptionForm form) {
        // Muayene başka bir doktora aitse burada reddedilir.
        medicalRecordService.getForDoctor(userId, recordId);
        List<Map<String, Object>> items = form.getItems().stream().map(PrescriptionService::toJsonRow).toList();
        return procedureRepository.createPrescription(recordId, form.getNotes(), jsonMapper.writeValueAsString(items));
    }

    /** Hastanın ilacı aldığını veya atladığını kaydeder. */
    @Transactional
    public void logUsage(Long userId, Long prescriptionId, MedicationLogForm form) {
        findOfPatient(userId, prescriptionId);
        PrescriptionItem item = itemRepository.findById(form.getItemId())
                .filter(candidate -> candidate.getPrescription().getPrescriptionId().equals(prescriptionId))
                .orElseThrow(() -> new ResourceNotFoundException("İlaç bu reçetede yok."));
        MedicationAdministrationLog log = new MedicationAdministrationLog();
        log.setPrescriptionItem(item);
        log.setStatus(form.getStatus());
        log.setNotes(StringUtils.hasText(form.getNotes()) ? form.getNotes().strip() : null);
        logRepository.saveAndFlush(log);
    }

    private PrescriptionDetail toDetail(Prescription prescription) {
        Long id = prescription.getPrescriptionId();
        Patient patient = prescription.getPatient();
        Doctor doctor = prescription.getDoctor();
        return new PrescriptionDetail(id, prescription.getMedicalRecord().getRecordId(),
                patient.getFirstName() + " " + patient.getLastName(),
                doctor.getFirstName() + " " + doctor.getLastName(), doctor.getDepartment().getDepartmentName(),
                prescription.getPrescriptionDate(), prescription.getNotes(),
                itemRepository.findByPrescription(id).stream().map(PrescriptionService::toItem).toList(),
                logRepository.findByPrescription(id).stream()
                        .map(log -> new PrescriptionDetail.UsageLog(
                                log.getPrescriptionItem().getMedication().getMedicationName(),
                                log.getTakenAt(), log.getStatus(), log.getNotes()))
                        .toList());
    }

    private static PrescriptionDetail.Item toItem(PrescriptionItem item) {
        Medication medication = item.getMedication();
        return new PrescriptionDetail.Item(item.getPrescriptionItemId(), medication.getMedicationName(),
                medication.getActiveIngredient(), medication.getDosageForm(), item.getDosage(), item.getFrequency(),
                item.getDurationDays(), item.getInstructions());
    }

    /** Anahtarlar, prosedürdeki jsonb_to_recordset sütun adlarıyla aynıdır. */
    private static Map<String, Object> toJsonRow(PrescriptionItemForm item) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("medication_id", item.getMedicationId());
        row.put("dosage", item.getDosage().strip());
        row.put("frequency", item.getFrequency().strip());
        row.put("duration_days", item.getDurationDays());
        row.put("instructions", StringUtils.hasText(item.getInstructions()) ? item.getInstructions().strip() : null);
        return row;
    }

    private Prescription find(Long id) {
        return prescriptionRepository.findDetailById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Reçete bulunamadı."));
    }

    private Prescription findOfPatient(Long userId, Long id) {
        Prescription prescription = find(id);
        requireOwner(prescription.getPatient().getPatientId(), accountLinkService.requirePatientId(userId));
        return prescription;
    }

    private static void requireOwner(Long ownerId, Long currentId) {
        if (!ownerId.equals(currentId)) {
            throw new AccessDeniedException("Reçete başka bir kullanıcıya ait.");
        }
    }
}
