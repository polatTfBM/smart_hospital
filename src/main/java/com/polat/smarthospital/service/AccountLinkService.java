package com.polat.smarthospital.service;

import com.polat.smarthospital.entity.Doctor;
import com.polat.smarthospital.entity.Patient;
import com.polat.smarthospital.exception.AccountNotLinkedException;
import com.polat.smarthospital.repository.DoctorRepository;
import com.polat.smarthospital.repository.PatientRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Oturumdaki hesabın hangi doktor veya hasta kaydına ait olduğunu bulur. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AccountLinkService {

    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;

    public Long requireDoctorId(Long userId) {
        return doctorRepository.findByUser_UserId(userId).map(Doctor::getDoctorId)
                .orElseThrow(() -> new AccountNotLinkedException("Hesabınız bir doktor kaydına bağlı değil."));
    }

    public Long requirePatientId(Long userId) {
        return patientRepository.findByUser_UserId(userId).map(Patient::getPatientId)
                .orElseThrow(() -> new AccountNotLinkedException("Hesabınız bir hasta kaydına bağlı değil."));
    }
}
