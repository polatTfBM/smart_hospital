package com.polat.smarthospital.repository;

import java.util.Optional;

import com.polat.smarthospital.entity.PatientActivationCode;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

/** hasta_etkinlestirme_kodlari tablosuna veri erişimi. */
public interface PatientActivationCodeRepository extends JpaRepository<PatientActivationCode, Long> {

    Optional<PatientActivationCode> findByPatient_PatientId(Long patientId);

    /** Kodu kilitler; eş zamanlı iki istek aynı kodu kullanamaz ve deneme sınırını aşamaz. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from PatientActivationCode c where c.patient.patientId = :patientId")
    Optional<PatientActivationCode> findForUpdateByPatient(Long patientId);

    @Modifying
    @Query("delete from PatientActivationCode c where c.patient.patientId = :patientId")
    void deleteByPatient(Long patientId);
}
