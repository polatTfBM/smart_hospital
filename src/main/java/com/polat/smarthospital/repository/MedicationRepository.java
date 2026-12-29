package com.polat.smarthospital.repository;

import java.util.List;

import com.polat.smarthospital.entity.Medication;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** ilaclar tablosuna veri erişimi. */
public interface MedicationRepository extends JpaRepository<Medication, Long> {

    /** İlaç adı veya etken madde ile arar; boş filtre bütün kayıtları getirir. */
    @Query("""
            select m from Medication m
            where lower(function('translate', concat(m.medicationName, ' ', m.activeIngredient),
                      'IİıĞğÜüŞşÖöÇç', 'iiigguussoocc')) like :pattern escape '\\'
              and (:filter = '' or m.dosageForm = :filter)
            """)
    Page<Medication> search(String pattern, String filter, Pageable pageable);

    /** Filtre kutusundaki seçenekler. */
    @Query("select distinct m.dosageForm from Medication m order by m.dosageForm")
    List<String> findDistinctDosageForms();

    List<Medication> findAllByOrderByMedicationNameAsc();

    boolean existsByMedicationNameIgnoreCase(String medicationName);

    boolean existsByMedicationNameIgnoreCaseAndMedicationIdNot(String medicationName, Long medicationId);

    /** Kaydı kullanan satır sayısı; sıfırdan büyükse kayıt silinmez. */
    @Query("select count(*) from PrescriptionItem x where x.medication.medicationId = :medicationId")
    long countUsages(Long medicationId);
}
