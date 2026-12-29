package com.polat.smarthospital.service;

import java.time.Duration;
import java.time.LocalDateTime;

import com.polat.smarthospital.dto.PatientAccountView;
import com.polat.smarthospital.dto.PatientActivationForm;
import com.polat.smarthospital.entity.Patient;
import com.polat.smarthospital.entity.PatientActivationCode;
import com.polat.smarthospital.entity.User;
import com.polat.smarthospital.enums.PatientAccountStatus;
import com.polat.smarthospital.enums.RoleName;
import com.polat.smarthospital.exception.DuplicateAccountException;
import com.polat.smarthospital.exception.FieldConflictException;
import com.polat.smarthospital.exception.ResourceNotFoundException;
import com.polat.smarthospital.repository.AvailabilityRepository;
import com.polat.smarthospital.repository.PatientActivationCodeRepository;
import com.polat.smarthospital.repository.PatientRepository;
import com.polat.smarthospital.repository.UserRepository;
import com.polat.smarthospital.security.ActivationCodeFormat;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Personelin eklediği hastanın giriş hesabını açması: görevli tek kullanımlık kod üretir, hasta kodla hesabını açar.
 * Buradan yalnızca hasta hesabı açılır.
 */
@Service
@Transactional(readOnly = true)
public class PatientActivationService {

    static final int MAX_FAILED_ATTEMPTS = 5;
    static final Duration VALIDITY = Duration.ofHours(72);

    private final PatientRepository patientRepository;
    private final PatientActivationCodeRepository codeRepository;
    private final UserRepository userRepository;
    private final UserAccountService userAccountService;
    private final AvailabilityRepository availabilityRepository;
    private final PasswordEncoder passwordEncoder;

    /** Hasta veya kod bulunamadığında da aynı sürede yanıt vermek için karşılaştırılan sahte özet. */
    private final String dummyHash;

    public PatientActivationService(PatientRepository patientRepository,
                                    PatientActivationCodeRepository codeRepository, UserRepository userRepository,
                                    UserAccountService userAccountService,
                                    AvailabilityRepository availabilityRepository, PasswordEncoder passwordEncoder) {
        this.patientRepository = patientRepository;
        this.codeRepository = codeRepository;
        this.userRepository = userRepository;
        this.userAccountService = userAccountService;
        this.availabilityRepository = availabilityRepository;
        this.passwordEncoder = passwordEncoder;
        this.dummyHash = passwordEncoder.encode(ActivationCodeFormat.generate());
    }

    public PatientAccountView getAccount(Long patientId) {
        Patient patient = patientRepository.findById(patientId).orElseThrow(PatientActivationService::notFound);
        if (patient.getUser() != null) {
            return new PatientAccountView(PatientAccountStatus.LINKED, null);
        }
        return codeRepository.findByPatient_PatientId(patientId)
                .map(code -> new PatientAccountView(statusOf(code), code.getExpiresAt()))
                .orElseGet(() -> new PatientAccountView(PatientAccountStatus.NO_CODE, null));
    }

    /**
     * Yeni kod üretir ve düz halini yalnızca bir kez döndürür; önceki kod geçersiz olur.
     *
     * @throws FieldConflictException hastanın hesabı varsa
     */
    @Transactional
    public String createCode(Long patientId, Long staffId) {
        Patient patient = patientRepository.findAndLockById(patientId).orElseThrow(PatientActivationService::notFound);
        if (patient.getUser() != null) {
            throw new FieldConflictException("patientId", "Bu hastanın zaten bir giriş hesabı var.");
        }
        PatientActivationCode code = codeRepository.findForUpdateByPatient(patientId)
                .orElseGet(PatientActivationCode::new);
        String plainCode = ActivationCodeFormat.generate();
        LocalDateTime now = availabilityRepository.now();
        code.setPatient(patient);
        code.setCodeHash(passwordEncoder.encode(ActivationCodeFormat.normalize(plainCode)));
        code.setCreatedBy(userRepository.getReferenceById(staffId));
        code.setCreatedAt(now);
        code.setExpiresAt(now.plus(VALIDITY));
        code.setUsedAt(null);
        code.setFailedAttempts(0);
        codeRepository.saveAndFlush(code);
        return plainCode;
    }

    /**
     * Kod doğruysa hasta hesabını açar, hasta kaydına bağlar ve kodu tüketir.
     * Kod reddedilince istisna fırlatmaz; yoksa artan deneme sayısı da geri alınırdı.
     *
     * @return kod kabul edildiyse true; ret nedeni bilerek açıklanmaz
     * @throws DuplicateAccountException kod doğru ama kullanıcı adı veya e-posta alınmışsa; kod tüketilmez
     */
    @Transactional
    public boolean activate(PatientActivationForm form) {
        Patient patient = patientRepository.findAndLockByNationalId(form.getNationalId()).orElse(null);
        PatientActivationCode code = patient == null ? null
                : codeRepository.findForUpdateByPatient(patient.getPatientId()).orElse(null);
        boolean matches = passwordEncoder.matches(ActivationCodeFormat.normalize(form.getCode()),
                code == null ? dummyHash : code.getCodeHash());
        if (code == null || patient.getUser() != null || statusOf(code) != PatientAccountStatus.CODE_ACTIVE) {
            return false;
        }
        if (!matches) {
            code.setFailedAttempts(code.getFailedAttempts() + 1);
            return false;
        }
        User account = userAccountService.createAccount(form.getUsername(), form.getEmail(), form.getPassword(),
                RoleName.PATIENT);
        patient.setUser(account);
        code.setUsedAt(availabilityRepository.now());
        codeRepository.flush();
        return true;
    }

    private PatientAccountStatus statusOf(PatientActivationCode code) {
        if (code.getUsedAt() != null) {
            return PatientAccountStatus.NO_CODE;
        }
        if (code.getFailedAttempts() >= MAX_FAILED_ATTEMPTS) {
            return PatientAccountStatus.CODE_BLOCKED;
        }
        return availabilityRepository.now().isBefore(code.getExpiresAt())
                ? PatientAccountStatus.CODE_ACTIVE : PatientAccountStatus.CODE_EXPIRED;
    }

    private static ResourceNotFoundException notFound() {
        return new ResourceNotFoundException("Hasta bulunamadı.");
    }
}
