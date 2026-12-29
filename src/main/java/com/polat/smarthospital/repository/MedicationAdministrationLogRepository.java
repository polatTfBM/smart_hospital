package com.polat.smarthospital.repository;

import java.util.List;

import com.polat.smarthospital.entity.MedicationAdministrationLog;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** ilac_kullanim_kayitlari tablosuna veri erişimi. */
public interface MedicationAdministrationLogRepository extends JpaRepository<MedicationAdministrationLog, Long> {

    /** Reçetedeki bütün ilaçların kullanım kayıtları, en yeni üstte. */
    @Query("""
            select l from MedicationAdministrationLog l join fetch l.prescriptionItem i join fetch i.medication
            where i.prescription.prescriptionId = :prescriptionId
            order by l.takenAt desc, l.logId desc
            """)
    List<MedicationAdministrationLog> findByPrescription(Long prescriptionId);
}
