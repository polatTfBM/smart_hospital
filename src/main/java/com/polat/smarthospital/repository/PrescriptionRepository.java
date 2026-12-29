package com.polat.smarthospital.repository;

import java.util.List;
import java.util.Optional;

import com.polat.smarthospital.dto.PrescriptionRow;
import com.polat.smarthospital.entity.Prescription;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** receteler tablosuna veri erişimi. */
public interface PrescriptionRepository extends JpaRepository<Prescription, Long> {

    /** Reçeteleri ilaç sayısıyla getirir; doktor veya hasta verilirse yalnızca onunkiler. */
    @Query(value = """
            select new com.polat.smarthospital.dto.PrescriptionRow(
                       r.prescriptionId, r.prescriptionDate, concat(p.firstName, ' ', p.lastName),
                       concat(d.firstName, ' ', d.lastName), count(i))
            from Prescription r join r.patient p join r.doctor d
            left join PrescriptionItem i on i.prescription = r
            where lower(function('translate', concat(p.firstName, ' ', p.lastName, ' ', d.firstName, ' ', d.lastName),
                      'IİıĞğÜüŞşÖöÇç', 'iiigguussoocc')) like :pattern escape '\\'
              and (:doctorId is null or d.doctorId = :doctorId)
              and (:patientId is null or p.patientId = :patientId)
            group by r.prescriptionId, r.prescriptionDate, p.firstName, p.lastName, d.firstName, d.lastName
            """,
            countQuery = """
            select count(r) from Prescription r join r.patient p join r.doctor d
            where lower(function('translate', concat(p.firstName, ' ', p.lastName, ' ', d.firstName, ' ', d.lastName),
                      'IİıĞğÜüŞşÖöÇç', 'iiigguussoocc')) like :pattern escape '\\'
              and (:doctorId is null or d.doctorId = :doctorId)
              and (:patientId is null or p.patientId = :patientId)
            """)
    Page<PrescriptionRow> search(String pattern, Long doctorId, Long patientId, Pageable pageable);

    @Query("""
            select r from Prescription r
            join fetch r.patient join fetch r.doctor d join fetch d.department join fetch r.medicalRecord
            where r.prescriptionId = :id
            """)
    Optional<Prescription> findDetailById(Long id);

    @Query("select r from Prescription r where r.medicalRecord.recordId = :recordId order by r.prescriptionId")
    List<Prescription> findByRecord(Long recordId);
}
