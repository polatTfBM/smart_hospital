package com.polat.smarthospital.service;

import com.polat.smarthospital.dto.PatientRegistrationForm;
import com.polat.smarthospital.entity.User;
import com.polat.smarthospital.enums.RoleName;
import com.polat.smarthospital.exception.DuplicateAccountException;
import com.polat.smarthospital.exception.RegistrationRejectedException;
import com.polat.smarthospital.repository.PatientRepository;
import com.polat.smarthospital.repository.UserRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Hastanın kendi hesabını açması. Çalışan hesapları buradan açılamaz. */
@Service
@RequiredArgsConstructor
public class PatientRegistrationService {

    private final PatientRepository patientRepository;
    private final UserRepository userRepository;
    private final PatientService patientService;
    private final UserAccountService userAccountService;

    /**
     * Hesabı, hasta kaydını ve aralarındaki bağlantıyı tek işlemde oluşturur; biri başarısız olursa
     * hepsi geri alınır. Rol her zaman PATIENT'tır. Var olan hasta kaydına bağlanmaz.
     *
     * @throws DuplicateAccountException     kullanıcı adı alınmışsa
     * @throws RegistrationRejectedException kimlik numarası veya e-posta kayıtlıysa
     */
    @Transactional
    public void register(PatientRegistrationForm form) {
        if (userRepository.existsByUsernameIgnoreCase(form.getUsername().strip())) {
            throw new DuplicateAccountException(DuplicateAccountException.USERNAME);
        }
        String email = form.getEmail().strip();
        if (patientRepository.existsByNationalId(form.getNationalId())
                || patientRepository.existsByEmail(email)
                || userRepository.existsByEmailIgnoreCase(email)) {
            throw new RegistrationRejectedException();
        }
        User account = userAccountService.createAccount(form.getUsername(), email, form.getPassword(),
                RoleName.PATIENT);
        Long patientId = patientService.create(form);
        patientRepository.findById(patientId).orElseThrow().setUser(account);
        patientRepository.flush();
    }
}
