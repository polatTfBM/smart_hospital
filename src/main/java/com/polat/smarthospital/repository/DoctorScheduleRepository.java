package com.polat.smarthospital.repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import com.polat.smarthospital.entity.DoctorSchedule;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** doktor_calisma_saatleri tablosuna veri erişimi. */
public interface DoctorScheduleRepository extends JpaRepository<DoctorSchedule, Long> {

    /** Doktor adına göre arar; doktor verilmezse bütün doktorların çalışma saatlerini getirir. */
    @Query(value = """
            select s from DoctorSchedule s join fetch s.doctor d join fetch d.department
            where lower(function('translate', concat(d.firstName, ' ', d.lastName),
                      'IİıĞğÜüŞşÖöÇç', 'iiigguussoocc')) like :pattern escape '\\'
              and (:doctorId is null or d.doctorId = :doctorId)
            """,
            countQuery = """
            select count(s) from DoctorSchedule s join s.doctor d
            where lower(function('translate', concat(d.firstName, ' ', d.lastName),
                      'IİıĞğÜüŞşÖöÇç', 'iiigguussoocc')) like :pattern escape '\\'
              and (:doctorId is null or d.doctorId = :doctorId)
            """)
    Page<DoctorSchedule> search(String pattern, Long doctorId, Pageable pageable);

    @Query("select s from DoctorSchedule s join fetch s.doctor d join fetch d.department where s.scheduleId = :id")
    Optional<DoctorSchedule> findDetailById(Long id);

    /** Aynı doktorun aynı gün çakışan başka çalışma aralığı sayısı. */
    @Query("""
            select count(s) from DoctorSchedule s
            where s.doctor.doctorId = :doctorId and s.workDate = :workDate
              and s.startTime < :endTime and s.endTime > :startTime
              and (:excludedId is null or s.scheduleId <> :excludedId)
            """)
    long countOverlaps(Long doctorId, LocalDate workDate, LocalTime startTime, LocalTime endTime, Long excludedId);
}
