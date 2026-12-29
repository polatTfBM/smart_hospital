package com.polat.smarthospital.repository;

import java.util.List;

import com.polat.smarthospital.entity.PrescriptionItem;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** recete_kalemleri tablosuna veri erişimi. */
public interface PrescriptionItemRepository extends JpaRepository<PrescriptionItem, Long> {

    @Query("""
            select i from PrescriptionItem i join fetch i.medication
            where i.prescription.prescriptionId = :prescriptionId order by i.prescriptionItemId
            """)
    List<PrescriptionItem> findByPrescription(Long prescriptionId);
}
