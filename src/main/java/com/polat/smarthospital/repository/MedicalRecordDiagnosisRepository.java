package com.polat.smarthospital.repository;

import java.util.List;

import com.polat.smarthospital.entity.MedicalRecordDiagnosis;
import com.polat.smarthospital.entity.MedicalRecordDiagnosisId;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** muayene_tanilari tablosuna veri erişimi. */
public interface MedicalRecordDiagnosisRepository extends JpaRepository<MedicalRecordDiagnosis, MedicalRecordDiagnosisId> {

    @Query("""
            select r from MedicalRecordDiagnosis r join fetch r.diagnosis d
            where r.medicalRecord.recordId = :recordId order by d.diagnosisCode
            """)
    List<MedicalRecordDiagnosis> findByRecord(Long recordId);
}
