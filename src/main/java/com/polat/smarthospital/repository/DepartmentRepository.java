package com.polat.smarthospital.repository;

import java.util.List;
import java.util.Optional;

import com.polat.smarthospital.dto.DepartmentView;
import com.polat.smarthospital.entity.Department;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** bolumler tablosuna veri erişimi. */
public interface DepartmentRepository extends JpaRepository<Department, Long> {

    /**
     * Bölümleri bağlı doktor sayısıyla getirir.
     * staffing: "with" doktoru olanlar, "without" doktoru olmayanlar, boş ise hepsi.
     */
    @Query(value = """
            select new com.polat.smarthospital.dto.DepartmentView(
                       d.departmentId, d.departmentName, d.description, count(doc))
            from Department d left join Doctor doc on doc.department = d
            where lower(function('translate', concat(d.departmentName, ' ', coalesce(d.description, '')),
                      'IİıĞğÜüŞşÖöÇç', 'iiigguussoocc')) like :pattern escape '\\'
            group by d.departmentId, d.departmentName, d.description
            having :staffing = '' or (:staffing = 'with' and count(doc) > 0)
                or (:staffing = 'without' and count(doc) = 0)
            """,
            countQuery = """
            select count(d) from Department d
            where lower(function('translate', concat(d.departmentName, ' ', coalesce(d.description, '')),
                      'IİıĞğÜüŞşÖöÇç', 'iiigguussoocc')) like :pattern escape '\\'
              and (:staffing = ''
                   or (:staffing = 'with' and exists (select x.doctorId from Doctor x where x.department = d))
                   or (:staffing = 'without' and not exists (select x.doctorId from Doctor x where x.department = d)))
            """)
    Page<DepartmentView> search(String pattern, String staffing, Pageable pageable);

    List<Department> findAllByOrderByDepartmentNameAsc();

    Optional<Department> findByDepartmentName(String departmentName);

    boolean existsByDepartmentNameIgnoreCase(String departmentName);

    boolean existsByDepartmentNameIgnoreCaseAndDepartmentIdNot(String departmentName, Long departmentId);
}
