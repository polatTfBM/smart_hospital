package com.polat.smarthospital.repository;

import java.util.List;

import com.polat.smarthospital.entity.ExaminationResult;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** tetkik_sonuclari tablosuna veri erişimi. */
public interface ExaminationResultRepository extends JpaRepository<ExaminationResult, Long> {

    @Query("""
            select r from ExaminationResult r join fetch r.examination
            where r.medicalRecord.recordId = :recordId order by r.resultDate desc, r.resultId desc
            """)
    List<ExaminationResult> findByRecord(Long recordId);

    /** Hastanın tetkik geçmişi; doktor verilirse yalnızca onun muayenelerindeki sonuçlar. */
    @Query(value = """
            select r from ExaminationResult r join fetch r.examination e join fetch r.medicalRecord m
            where m.patient.patientId = :patientId and (:doctorId is null or m.doctor.doctorId = :doctorId)
            """,
            countQuery = """
            select count(r) from ExaminationResult r join r.medicalRecord m
            where m.patient.patientId = :patientId and (:doctorId is null or m.doctor.doctorId = :doctorId)
            """)
    Page<ExaminationResult> findHistory(Long patientId, Long doctorId, Pageable pageable);
}
