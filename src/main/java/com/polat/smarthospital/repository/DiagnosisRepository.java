package com.polat.smarthospital.repository;

import java.util.List;

import com.polat.smarthospital.entity.Diagnosis;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** tanilar tablosuna veri erişimi. */
public interface DiagnosisRepository extends JpaRepository<Diagnosis, Long> {

    /** Tanı kodu veya adı ile arar; filtre: "used" kullanılanlar, "unused" kullanılmayanlar, boş ise hepsi. */
    @Query("""
            select d from Diagnosis d
            where lower(function('translate', concat(d.diagnosisCode, ' ', d.diagnosisName),
                      'IİıĞğÜüŞşÖöÇç', 'iiigguussoocc')) like :pattern escape '\\'
              and (:filter = ''
                   or (:filter = 'used' and exists (select 1 from MedicalRecordDiagnosis x where x.diagnosis = d))
                   or (:filter = 'unused' and not exists (select 1 from MedicalRecordDiagnosis x where x.diagnosis = d)))
            """)
    Page<Diagnosis> search(String pattern, String filter, Pageable pageable);

    /** Muayene ekranındaki seçim kutusu için kod veya ada göre en fazla 50 tanı. */
    @Query("""
            select d from Diagnosis d
            where lower(function('translate', concat(d.diagnosisCode, ' ', d.diagnosisName),
                      'IİıĞğÜüŞşÖöÇç', 'iiigguussoocc')) like :pattern escape '\\'
            order by d.diagnosisCode limit 50
            """)
    List<Diagnosis> findForSelection(String pattern);

    boolean existsByDiagnosisCodeIgnoreCase(String diagnosisCode);

    boolean existsByDiagnosisCodeIgnoreCaseAndDiagnosisIdNot(String diagnosisCode, Long diagnosisId);

    /** Kaydı kullanan satır sayısı; sıfırdan büyükse kayıt silinmez. */
    @Query("select count(*) from MedicalRecordDiagnosis x where x.diagnosis.diagnosisId = :diagnosisId")
    long countUsages(Long diagnosisId);
}
