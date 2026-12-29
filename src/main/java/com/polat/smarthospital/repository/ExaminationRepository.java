package com.polat.smarthospital.repository;

import java.util.List;

import com.polat.smarthospital.entity.Examination;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** tetkikler tablosuna veri erişimi. */
public interface ExaminationRepository extends JpaRepository<Examination, Long> {

    /** Tetkik adı ile arar; boş filtre bütün kayıtları getirir. */
    @Query("""
            select e from Examination e
            where lower(function('translate', e.examinationName,
                      'IİıĞğÜüŞşÖöÇç', 'iiigguussoocc')) like :pattern escape '\\'
              and (:filter = '' or e.examinationType = :filter)
            """)
    Page<Examination> search(String pattern, String filter, Pageable pageable);

    /** Filtre kutusundaki seçenekler. */
    @Query("select distinct e.examinationType from Examination e order by e.examinationType")
    List<String> findDistinctExaminationTypes();

    List<Examination> findAllByOrderByExaminationNameAsc();

    boolean existsByExaminationNameIgnoreCase(String examinationName);

    boolean existsByExaminationNameIgnoreCaseAndExaminationIdNot(String examinationName, Long examinationId);

    /** Kaydı kullanan satır sayısı; sıfırdan büyükse kayıt silinmez. */
    @Query("select count(*) from ExaminationResult x where x.examination.examinationId = :examinationId")
    long countUsages(Long examinationId);
}
