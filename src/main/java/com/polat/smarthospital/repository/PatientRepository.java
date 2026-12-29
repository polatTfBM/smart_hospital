package com.polat.smarthospital.repository;

import java.util.Optional;

import com.polat.smarthospital.entity.Patient;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

/** hastalar tablosuna veri erişimi. */
public interface PatientRepository extends JpaRepository<Patient, Long> {

    /** Ada veya kimlik numarasına göre arar; boş cinsiyet bütün kayıtları getirir. */
    @Query("""
            select p from Patient p
            where (lower(function('translate', concat(p.firstName, ' ', p.lastName),
                       'IİıĞğÜüŞşÖöÇç', 'iiigguussoocc')) like :pattern escape '\\'
                   or p.nationalId like :pattern escape '\\')
              and (:gender = '' or p.gender = :gender)
            """)
    Page<Patient> search(String pattern, String gender, Pageable pageable);

    boolean existsByNationalId(String nationalId);

    /** Hastayı kilitleyerek getirir; aynı hastanın iki hesaba bağlanmasını önler. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Patient p where p.nationalId = :nationalId")
    Optional<Patient> findAndLockByNationalId(String nationalId);

    /** Hastayı kilitleyerek getirir; kod üretilirken hastaya hesap bağlanmasını önler. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Patient p where p.patientId = :id")
    Optional<Patient> findAndLockById(Long id);

    Optional<Patient> findByUser_UserId(Long userId);

    boolean existsByNationalIdAndPatientIdNot(String nationalId, Long patientId);

    boolean existsByEmail(String email);

    boolean existsByEmailAndPatientIdNot(String email, Long patientId);

    /** Hastanın randevusu, muayene kaydı veya reçetesi varsa sıfırdan büyük döner. */
    @Query("""
            select count(p) from Patient p
            where p.patientId = :patientId
              and (exists (select a.appointmentId from Appointment a where a.patient = p)
                   or exists (select m.recordId from MedicalRecord m where m.patient = p)
                   or exists (select r.prescriptionId from Prescription r where r.patient = p))
            """)
    long countLinkedRecords(Long patientId);

    /** Doktorun randevu veya muayene kaydı bulunan hastaları. */
    @Query("""
            select p from Patient p
            where (exists (select a.appointmentId from Appointment a
                           where a.patient = p and a.doctor.doctorId = :doctorId)
                   or exists (select m.recordId from MedicalRecord m
                              where m.patient = p and m.doctor.doctorId = :doctorId))
              and (lower(function('translate', concat(p.firstName, ' ', p.lastName),
                       'IİıĞğÜüŞşÖöÇç', 'iiigguussoocc')) like :pattern escape '\\'
                   or p.nationalId like :pattern escape '\\')
              and (:gender = '' or p.gender = :gender)
            """)
    Page<Patient> searchByDoctor(Long doctorId, String pattern, String gender, Pageable pageable);

    /** Hasta, doktorun randevusunda veya muayenesinde yer alıyorsa sıfırdan büyük döner. */
    @Query("""
            select count(p) from Patient p
            where p.patientId = :patientId
              and (exists (select a.appointmentId from Appointment a
                           where a.patient = p and a.doctor.doctorId = :doctorId)
                   or exists (select m.recordId from MedicalRecord m
                              where m.patient = p and m.doctor.doctorId = :doctorId))
            """)
    long countByDoctor(Long patientId, Long doctorId);
}
