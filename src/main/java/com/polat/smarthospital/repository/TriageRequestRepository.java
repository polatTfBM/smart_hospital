package com.polat.smarthospital.repository;

import java.util.List;
import java.util.Optional;

import com.polat.smarthospital.entity.TriageRequest;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

/** sikayet_basvurulari tablosuna veri erişimi. */
public interface TriageRequestRepository extends JpaRepository<TriageRequest, Long> {

    /** Danışma listesi: önce bekleyenler, içinde en acil ve en eski olan üstte; boş durum hepsini getirir. */
    @Query(value = """
            select r from TriageRequest r
            join fetch r.patient left join fetch r.suggestedDepartment left join fetch r.appointment
            where :status = '' or r.status = :status
            order by case r.status when 'Bekliyor' then 0 else 1 end,
                     case when r.status <> 'Bekliyor' then 0 when r.urgency = 'Acil' then 1
                          when r.urgency = 'Ciddi' then 2 else 3 end,
                     r.resolvedAt desc, r.createdAt, r.requestId
            """,
            countQuery = "select count(r) from TriageRequest r where :status = '' or r.status = :status")
    Page<TriageRequest> search(String status, Pageable pageable);

    @Query("""
            select r from TriageRequest r
            join fetch r.patient left join fetch r.suggestedDepartment
            left join fetch r.appointment left join fetch r.resolvedBy
            where r.requestId = :id
            """)
    Optional<TriageRequest> findDetailById(Long id);

    /** Başvuruyu kilitler; iki görevlinin aynı başvuruyu sonuçlandırmasını önler. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from TriageRequest r where r.requestId = :id")
    Optional<TriageRequest> findForUpdate(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from TriageRequest r where r.patient.patientId = :patientId and r.status = :status")
    Optional<TriageRequest> findForUpdateByPatient(Long patientId, String status);

    @Query("""
            select r from TriageRequest r
            join fetch r.patient left join fetch r.suggestedDepartment left join fetch r.appointment
            where r.patient.patientId = :patientId
            order by r.createdAt desc, r.requestId desc
            limit 10
            """)
    List<TriageRequest> findLatestByPatient(Long patientId);

    long countByStatus(String status);
}
