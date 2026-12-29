package com.polat.smarthospital.repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import com.polat.smarthospital.entity.Appointment;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

/** randevular tablosuna veri erişimi. */
public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    /** Hasta ya da doktor adına veya T.C. kimlik numarasına göre arar; boş (null) filtreler uygulanmaz. */
    @Query(value = """
            select a from Appointment a
            join fetch a.patient p join fetch a.doctor d join fetch d.department dep
            join fetch a.priority pr join fetch a.status st
            where (lower(function('translate', concat(p.firstName, ' ', p.lastName, ' ', d.firstName, ' ', d.lastName),
                       'IİıĞğÜüŞşÖöÇç', 'iiigguussoocc')) like :pattern escape '\\'
                   or p.nationalId like :pattern escape '\\')
              and (:patientId is null or p.patientId = :patientId)
              and (:doctorId is null or d.doctorId = :doctorId)
              and (:departmentId is null or dep.departmentId = :departmentId)
              and (:priorityId is null or pr.priorityId = :priorityId)
              and (:statusId is null or st.statusId = :statusId)
              and (cast(:date as LocalDate) is null or a.appointmentDate = :date)
            """,
            countQuery = """
            select count(a) from Appointment a join a.patient p join a.doctor d
            where (lower(function('translate', concat(p.firstName, ' ', p.lastName, ' ', d.firstName, ' ', d.lastName),
                       'IİıĞğÜüŞşÖöÇç', 'iiigguussoocc')) like :pattern escape '\\'
                   or p.nationalId like :pattern escape '\\')
              and (:patientId is null or p.patientId = :patientId)
              and (:doctorId is null or d.doctorId = :doctorId)
              and (:departmentId is null or d.department.departmentId = :departmentId)
              and (:priorityId is null or a.priority.priorityId = :priorityId)
              and (:statusId is null or a.status.statusId = :statusId)
              and (cast(:date as LocalDate) is null or a.appointmentDate = :date)
            """)
    Page<Appointment> search(String pattern, Long patientId, Long doctorId, Long departmentId, Long priorityId,
                             Long statusId, LocalDate date, Pageable pageable);

    @Query("""
            select a from Appointment a
            join fetch a.patient join fetch a.doctor d join fetch d.department
            join fetch a.priority join fetch a.status
            where a.appointmentId = :id
            """)
    Optional<Appointment> findDetailById(Long id);

    /** Güncelleme bitene kadar satırı kilitler; araya giren iptal veya muayenenin durumu ezilmez. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Appointment a where a.appointmentId = :id")
    Optional<Appointment> findForUpdate(Long id);

    /** Takvim görünümü: iki tarih arasındaki randevular; doktor verilmezse hepsi. */
    @Query("""
            select a from Appointment a
            join fetch a.patient join fetch a.doctor d join fetch d.department
            join fetch a.priority join fetch a.status st
            where a.appointmentDate between :from and :to
              and (:doctorId is null or d.doctorId = :doctorId)
              and st.statusName <> :excludedStatus
            order by a.appointmentDate, a.appointmentTime, a.appointmentId
            """)
    List<Appointment> findBetween(LocalDate from, LocalDate to, Long doctorId, String excludedStatus);

    /** Verilen andan sonraki, belirtilen durumlardaki randevular; en yakın olan üstte. */
    @Query("""
            select a from Appointment a
            join fetch a.patient p join fetch a.doctor d join fetch d.department
            join fetch a.priority join fetch a.status st
            where (a.appointmentDate > :date or (a.appointmentDate = :date and a.appointmentTime >= :time))
              and (:doctorId is null or d.doctorId = :doctorId)
              and (:patientId is null or p.patientId = :patientId)
              and st.statusName in :statusNames
            order by a.appointmentDate, a.appointmentTime, a.appointmentId
            """)
    List<Appointment> findUpcoming(LocalDate date, LocalTime time, Long doctorId, Long patientId,
                                   List<String> statusNames, Limit limit);

    /** Çalışma aralığına bağlı, henüz sonuçlanmamış randevular. */
    @Query("""
            select a from Appointment a
            where a.schedule.scheduleId = :scheduleId and a.status.statusName in :statusNames
            """)
    List<Appointment> findBySchedule(Long scheduleId, List<String> statusNames);
}
