package com.polat.smarthospital.repository;

import java.util.Optional;

import com.polat.smarthospital.entity.MedicalRecord;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** muayene_kayitlari tablosuna veri erişimi. */
public interface MedicalRecordRepository extends JpaRepository<MedicalRecord, Long> {

    /** Hasta veya doktor adına göre arar; followUp verilirse yalnızca o takip durumundakileri getirir. */
    @Query(value = """
            select m from MedicalRecord m
            join fetch m.patient p join fetch m.doctor d join fetch d.department
            where lower(function('translate', concat(p.firstName, ' ', p.lastName, ' ', d.firstName, ' ', d.lastName),
                      'IİıĞğÜüŞşÖöÇç', 'iiigguussoocc')) like :pattern escape '\\'
              and (:doctorId is null or d.doctorId = :doctorId)
              and (:patientId is null or p.patientId = :patientId)
              and (:followUp is null or m.followUpRequired = :followUp)
            """,
            countQuery = """
            select count(m) from MedicalRecord m join m.patient p join m.doctor d
            where lower(function('translate', concat(p.firstName, ' ', p.lastName, ' ', d.firstName, ' ', d.lastName),
                      'IİıĞğÜüŞşÖöÇç', 'iiigguussoocc')) like :pattern escape '\\'
              and (:doctorId is null or d.doctorId = :doctorId)
              and (:patientId is null or p.patientId = :patientId)
              and (:followUp is null or m.followUpRequired = :followUp)
            """)
    Page<MedicalRecord> search(String pattern, Long doctorId, Long patientId, Boolean followUp, Pageable pageable);

    @Query("""
            select m from MedicalRecord m
            join fetch m.patient join fetch m.doctor d join fetch d.department
            where m.recordId = :id
            """)
    Optional<MedicalRecord> findDetailById(Long id);

    @Query("select m.recordId from MedicalRecord m where m.appointment.appointmentId = :appointmentId")
    Optional<Long> findIdByAppointment(Long appointmentId);
}
