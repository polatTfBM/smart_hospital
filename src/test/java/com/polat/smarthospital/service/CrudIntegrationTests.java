package com.polat.smarthospital.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.Locale;
import java.util.UUID;

import com.polat.smarthospital.dto.DepartmentForm;
import com.polat.smarthospital.dto.DoctorCreateForm;
import com.polat.smarthospital.dto.DoctorForm;
import com.polat.smarthospital.dto.ListQuery;
import com.polat.smarthospital.dto.PatientForm;
import com.polat.smarthospital.exception.FieldConflictException;
import com.polat.smarthospital.exception.RecordInUseException;
import com.polat.smarthospital.exception.ResourceNotFoundException;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * Ekleme, listeleme, güncelleme, arama ve silmeyi gerçek PostgreSQL üzerinde dener.
 * Her test kendi işlemini geri aldığı için veritabanında kayıt bırakmaz.
 */
@SpringBootTest
@Transactional
class CrudIntegrationTests {

    /** Mevcut kayıtlarla karışmayan, yalnızca harflerden oluşan deneme etiketi. */
    private final String tag = "Zz" + UUID.randomUUID().toString().replaceAll("[^a-f]", "") + "ığ";

    @Autowired
    private PatientService patientService;
    @Autowired
    private DoctorService doctorService;
    @Autowired
    private DepartmentService departmentService;

    @Test
    void patientCrud() {
        PatientForm form = patientForm("99999999990");
        Long id = patientService.create(form);
        assertThat(patientService.search(query(tag.toUpperCase(Locale.forLanguageTag("tr")))).getTotalElements())
                .isEqualTo(1);
        assertThat(patientService.search(query("99999999990")).getContent().getFirst().id()).isEqualTo(id);

        form.setPhone("0500 111 11 11");
        patientService.update(id, form);
        assertThat(patientService.getView(id).phone()).isEqualTo("0500 111 11 11");

        patientService.delete(id);
        assertThatThrownBy(() -> patientService.getView(id)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void duplicateNationalIdIsReportedOnItsField() {
        patientService.create(patientForm("99999999991"));
        assertThatThrownBy(() -> patientService.create(patientForm("99999999991")))
                .isInstanceOfSatisfying(FieldConflictException.class,
                        exception -> assertThat(exception.getField()).isEqualTo("nationalId"));
    }

    @Test
    void doctorAndDepartmentCrud() {
        DepartmentForm departmentForm = new DepartmentForm();
        departmentForm.setDepartmentName(tag);
        Long departmentId = departmentService.create(departmentForm);

        DoctorCreateForm create = new DoctorCreateForm();
        create.setFirstName(tag);
        create.setLastName("Deneme");
        create.setDepartmentId(departmentId);
        create.setSpecialization("Deneme");
        create.setUsername(tag);
        create.setEmail(tag.replaceAll("[ığ]", "") + "@example.com");
        create.setTemporaryPassword("deneme-parolasi");
        Long doctorId = doctorService.create(create);

        assertThat(doctorService.search(new ListQuery(tag, departmentId.toString(), null, null, null))
                .getTotalElements()).isEqualTo(1);
        assertThat(departmentService.search(new ListQuery(tag, "with", "doctorCount", "desc", null))
                .getContent().getFirst().doctorCount()).isEqualTo(1);

        DoctorForm update = doctorService.getForm(doctorId);
        update.setSpecialization("Güncel uzmanlık");
        doctorService.update(doctorId, update);
        assertThat(doctorService.getView(doctorId).specialization()).isEqualTo("Güncel uzmanlık");

        departmentForm.setDescription("Güncel açıklama");
        departmentService.update(departmentId, departmentForm);
        assertThat(departmentService.getView(departmentId).description()).isEqualTo("Güncel açıklama");

        assertThatThrownBy(() -> departmentService.delete(departmentId)).isInstanceOf(RecordInUseException.class);
        doctorService.delete(doctorId);
        departmentService.delete(departmentId);
        assertThatThrownBy(() -> departmentService.getView(departmentId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    private ListQuery query(String text) {
        return new ListQuery(text, null, null, null, null);
    }

    private PatientForm patientForm(String nationalId) {
        PatientForm form = new PatientForm();
        form.setFirstName(tag);
        form.setLastName("Deneme");
        form.setNationalId(nationalId);
        form.setBirthDate(LocalDate.of(1990, 1, 1));
        form.setGender("Diğer");
        form.setPhone("0500 000 00 00");
        return form;
    }
}
