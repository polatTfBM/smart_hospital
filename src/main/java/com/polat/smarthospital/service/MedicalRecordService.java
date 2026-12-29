package com.polat.smarthospital.service;

import java.util.Map;
import java.util.Optional;

import com.polat.smarthospital.dto.ExaminationResultForm;
import com.polat.smarthospital.dto.ExaminationResultView;
import com.polat.smarthospital.dto.ListQuery;
import com.polat.smarthospital.dto.MedicalRecordDetail;
import com.polat.smarthospital.dto.MedicalRecordForm;
import com.polat.smarthospital.dto.MedicalRecordRow;
import com.polat.smarthospital.dto.PatientView;
import com.polat.smarthospital.dto.RecordDiagnosisForm;
import com.polat.smarthospital.dto.SearchText;
import com.polat.smarthospital.entity.Diagnosis;
import com.polat.smarthospital.entity.Examination;
import com.polat.smarthospital.entity.ExaminationResult;
import com.polat.smarthospital.entity.MedicalRecord;
import com.polat.smarthospital.entity.MedicalRecordDiagnosis;
import com.polat.smarthospital.entity.MedicalRecordDiagnosisId;
import com.polat.smarthospital.exception.FieldConflictException;
import com.polat.smarthospital.exception.ResourceNotFoundException;
import com.polat.smarthospital.repository.DiagnosisRepository;
import com.polat.smarthospital.repository.ExaminationRepository;
import com.polat.smarthospital.repository.ExaminationResultRepository;
import com.polat.smarthospital.repository.MedicalProcedureRepository;
import com.polat.smarthospital.repository.MedicalRecordDiagnosisRepository;
import com.polat.smarthospital.repository.MedicalRecordRepository;
import com.polat.smarthospital.repository.PatientRepository;
import com.polat.smarthospital.repository.PrescriptionRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/** Muayene kayıtlarının iş kuralları; doktor ve hasta yalnızca kendi kayıtlarına erişir. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MedicalRecordService {

    /** Listede yalnızca takip gerektiren hastaları gösteren filtre değeri. */
    static final String FOLLOW_UP = "follow-up";

    private static final Map<String, String[]> SORTS = Map.of(
            "name", new String[] {"p.firstName", "p.lastName", "m.recordId"},
            "date", new String[] {"m.examinationDate", "m.recordId"});
    private static final Map<String, String[]> RESULT_SORTS = Map.of(
            "name", new String[] {"e.examinationName", "r.resultId"},
            "date", new String[] {"r.resultDate", "r.resultId"});
    private static final Map<String, String[]> PATIENT_SORTS = Map.of(
            "name", new String[] {"p.firstName", "p.lastName", "p.patientId"},
            "birthDate", new String[] {"p.birthDate", "p.patientId"});

    private final MedicalRecordRepository recordRepository;
    private final MedicalRecordDiagnosisRepository recordDiagnosisRepository;
    private final ExaminationResultRepository resultRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final DiagnosisRepository diagnosisRepository;
    private final ExaminationRepository examinationRepository;
    private final PatientRepository patientRepository;
    private final MedicalProcedureRepository procedureRepository;
    private final AppointmentService appointmentService;
    private final AccountLinkService accountLinkService;

    public Page<MedicalRecordRow> searchForDoctor(Long userId, ListQuery query) {
        return search(query, accountLinkService.requireDoctorId(userId), null);
    }

    public Page<MedicalRecordRow> searchForPatient(Long userId, ListQuery query) {
        return search(query, null, accountLinkService.requirePatientId(userId));
    }

    public Page<ExaminationResultView> searchResultsForPatient(Long userId, ListQuery query) {
        return resultRepository
                .findHistory(accountLinkService.requirePatientId(userId), null, query.toPageable(RESULT_SORTS))
                .map(ExaminationResultView::from);
    }

    /** Doktorun randevusunda veya muayenesinde yer alan hastalar. */
    public Page<PatientView> searchPatientsOfDoctor(Long userId, ListQuery query) {
        return patientRepository.searchByDoctor(accountLinkService.requireDoctorId(userId),
                        SearchText.toPattern(query.q()), query.filter(), query.toPageable(PATIENT_SORTS))
                .map(PatientView::from);
    }

    public PatientView getPatientOfDoctor(Long userId, Long patientId) {
        PatientView patient = patientRepository.findById(patientId).map(PatientView::from)
                .orElseThrow(() -> new ResourceNotFoundException("Hasta bulunamadı."));
        if (patientRepository.countByDoctor(patientId, accountLinkService.requireDoctorId(userId)) == 0) {
            throw new AccessDeniedException("Hasta bu doktora kayıtlı değil.");
        }
        return patient;
    }

    /** Hastanın bu doktordaki muayene geçmişi. */
    public Page<MedicalRecordRow> getHistory(Long userId, Long patientId, ListQuery query) {
        return search(query, accountLinkService.requireDoctorId(userId), patientId);
    }

    /** Hastanın bu doktordaki tetkik geçmişi. */
    public Page<ExaminationResultView> getResultHistory(Long userId, Long patientId, ListQuery query) {
        return resultRepository.findHistory(patientId, accountLinkService.requireDoctorId(userId),
                query.toPageable(RESULT_SORTS)).map(ExaminationResultView::from);
    }

    public MedicalRecordDetail getForDoctor(Long userId, Long recordId) {
        return toDetail(findOfDoctor(userId, recordId));
    }

    public MedicalRecordDetail getForPatient(Long userId, Long recordId) {
        MedicalRecord record = find(recordId);
        requireOwner(record.getPatient().getPatientId(), accountLinkService.requirePatientId(userId));
        return toDetail(record);
    }

    public MedicalRecordForm getForm(Long userId, Long recordId) {
        MedicalRecord record = findOfDoctor(userId, recordId);
        MedicalRecordForm form = new MedicalRecordForm();
        form.setSymptoms(record.getSymptoms());
        form.setExaminationNotes(record.getExaminationNotes());
        form.setFollowUpRequired(record.isFollowUpRequired());
        return form;
    }

    /** Randevunun muayenesi yapılmışsa kaydın kimliği. */
    public Optional<Long> findIdByAppointment(Long userId, Long appointmentId) {
        appointmentService.getForDoctor(userId, appointmentId);
        return recordRepository.findIdByAppointment(appointmentId);
    }

    /** Muayeneyi sp_create_medical_record prosedürüyle ekler; trigger randevuyu tamamlar. */
    @Transactional
    public Long create(Long userId, Long appointmentId, MedicalRecordForm form) {
        appointmentService.getForDoctor(userId, appointmentId);
        return procedureRepository.createRecord(appointmentId, form.getSymptoms(), form.getExaminationNotes(),
                form.isFollowUpRequired());
    }

    @Transactional
    public void update(Long userId, Long recordId, MedicalRecordForm form) {
        MedicalRecord record = findOfDoctor(userId, recordId);
        record.setSymptoms(form.getSymptoms().strip());
        record.setExaminationNotes(emptyToNull(form.getExaminationNotes()));
        record.setFollowUpRequired(form.isFollowUpRequired());
        recordRepository.saveAndFlush(record);
    }

    @Transactional
    public void addDiagnosis(Long userId, Long recordId, RecordDiagnosisForm form) {
        MedicalRecord record = findOfDoctor(userId, recordId);
        Diagnosis diagnosis = diagnosisRepository.findById(form.getDiagnosisId())
                .orElseThrow(() -> new FieldConflictException("diagnosisId", "Seçilen tanı artık yok."));
        if (recordDiagnosisRepository.existsById(new MedicalRecordDiagnosisId(recordId, diagnosis.getDiagnosisId()))) {
            throw new FieldConflictException("diagnosisId", "Bu tanı muayenede zaten var.");
        }
        MedicalRecordDiagnosis line = new MedicalRecordDiagnosis();
        line.setMedicalRecord(record);
        line.setDiagnosis(diagnosis);
        line.setNotes(emptyToNull(form.getNotes()));
        recordDiagnosisRepository.saveAndFlush(line);
    }

    @Transactional
    public void removeDiagnosis(Long userId, Long recordId, Long diagnosisId) {
        findOfDoctor(userId, recordId);
        MedicalRecordDiagnosis line = recordDiagnosisRepository
                .findById(new MedicalRecordDiagnosisId(recordId, diagnosisId))
                .orElseThrow(() -> new ResourceNotFoundException("Tanı bu muayenede yok."));
        recordDiagnosisRepository.delete(line);
    }

    @Transactional
    public void addResult(Long userId, Long recordId, ExaminationResultForm form) {
        MedicalRecord record = findOfDoctor(userId, recordId);
        Examination examination = examinationRepository.findById(form.getExaminationId())
                .orElseThrow(() -> new FieldConflictException("examinationId", "Seçilen tetkik artık yok."));
        ExaminationResult result = new ExaminationResult();
        result.setMedicalRecord(record);
        result.setExamination(examination);
        result.setResultValue(form.getResultValue().strip());
        result.setNotes(emptyToNull(form.getNotes()));
        resultRepository.saveAndFlush(result);
    }

    @Transactional
    public void removeResult(Long userId, Long recordId, Long resultId) {
        findOfDoctor(userId, recordId);
        ExaminationResult result = resultRepository.findById(resultId)
                .filter(candidate -> candidate.getMedicalRecord().getRecordId().equals(recordId))
                .orElseThrow(() -> new ResourceNotFoundException("Tetkik sonucu bu muayenede yok."));
        resultRepository.delete(result);
    }

    private Page<MedicalRecordRow> search(ListQuery query, Long doctorId, Long patientId) {
        Boolean followUp = FOLLOW_UP.equals(query.filter()) ? Boolean.TRUE : null;
        return recordRepository
                .search(SearchText.toPattern(query.q()), doctorId, patientId, followUp, query.toPageable(SORTS))
                .map(MedicalRecordRow::from);
    }

    private MedicalRecordDetail toDetail(MedicalRecord record) {
        Long id = record.getRecordId();
        return new MedicalRecordDetail(MedicalRecordRow.from(record), record.getExaminationNotes(),
                recordDiagnosisRepository.findByRecord(id).stream()
                        .map(line -> new MedicalRecordDetail.DiagnosisLine(line.getDiagnosis().getDiagnosisId(),
                                line.getDiagnosis().getDiagnosisCode(), line.getDiagnosis().getDiagnosisName(),
                                line.getNotes()))
                        .toList(),
                resultRepository.findByRecord(id).stream().map(ExaminationResultView::from).toList(),
                prescriptionRepository.findByRecord(id).stream()
                        .map(prescription -> new MedicalRecordDetail.PrescriptionLink(
                                prescription.getPrescriptionId(), prescription.getPrescriptionDate()))
                        .toList());
    }

    private MedicalRecord find(Long recordId) {
        return recordRepository.findDetailById(recordId)
                .orElseThrow(() -> new ResourceNotFoundException("Muayene kaydı bulunamadı."));
    }

    private MedicalRecord findOfDoctor(Long userId, Long recordId) {
        MedicalRecord record = find(recordId);
        requireOwner(record.getDoctor().getDoctorId(), accountLinkService.requireDoctorId(userId));
        return record;
    }

    private static void requireOwner(Long ownerId, Long currentId) {
        if (!ownerId.equals(currentId)) {
            throw new AccessDeniedException("Muayene kaydı başka bir kullanıcıya ait.");
        }
    }

    private static String emptyToNull(String value) {
        return StringUtils.hasText(value) ? value.strip() : null;
    }
}
