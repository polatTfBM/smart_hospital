package com.polat.smarthospital.repository;

import java.util.List;
import java.util.Optional;

import com.polat.smarthospital.entity.Doctor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** doktorlar tablosuna veri erişimi. */
public interface DoctorRepository extends JpaRepository<Doctor, Long> {

    /** Ada veya uzmanlığa göre arar; bölüm verilmezse bütün bölümleri getirir. */
    @Query(value = """
            select d from Doctor d join fetch d.department dep join fetch d.user u
            where lower(function('translate', concat(d.firstName, ' ', d.lastName, ' ', d.specialization),
                      'IİıĞğÜüŞşÖöÇç', 'iiigguussoocc')) like :pattern escape '\\'
              and (:departmentId is null or dep.departmentId = :departmentId)
            """,
            countQuery = """
            select count(d) from Doctor d
            where lower(function('translate', concat(d.firstName, ' ', d.lastName, ' ', d.specialization),
                      'IİıĞğÜüŞşÖöÇç', 'iiigguussoocc')) like :pattern escape '\\'
              and (:departmentId is null or d.department.departmentId = :departmentId)
            """)
    Page<Doctor> search(String pattern, Long departmentId, Pageable pageable);

    /** Doktoru bölümü ve hesabıyla birlikte tek sorguda getirir. */
    @Query("select d from Doctor d join fetch d.department join fetch d.user where d.doctorId = :doctorId")
    Optional<Doctor> findDetailById(Long doctorId);

    Optional<Doctor> findByUser_UserId(Long userId);

    long countByDepartment_DepartmentId(Long departmentId);

    /** Doktorun randevusu, çalışma saati, muayene kaydı veya reçetesi varsa sıfırdan büyük döner. */
    @Query("""
            select count(d) from Doctor d
            where d.doctorId = :doctorId
              and (exists (select a.appointmentId from Appointment a where a.doctor = d)
                   or exists (select s.scheduleId from DoctorSchedule s where s.doctor = d)
                   or exists (select m.recordId from MedicalRecord m where m.doctor = d)
                   or exists (select r.prescriptionId from Prescription r where r.doctor = d))
            """)
    long countLinkedRecords(Long doctorId);

    /** Seçim kutuları için hesabı aktif doktorlar; bölüm verilmezse bütün bölümler. */
    @Query("""
            select d from Doctor d join fetch d.department dep join fetch d.user u
            where u.active = true and (:departmentId is null or dep.departmentId = :departmentId)
            order by d.firstName, d.lastName, d.doctorId
            """)
    List<Doctor> findActive(Long departmentId);
}
