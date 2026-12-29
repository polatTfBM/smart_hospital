package com.polat.smarthospital.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;

import com.polat.smarthospital.dto.DepartmentForm;
import com.polat.smarthospital.dto.DoctorCreateForm;
import com.polat.smarthospital.dto.PatientForm;
import com.polat.smarthospital.dto.UserCreateForm;
import com.polat.smarthospital.enums.RoleName;
import com.polat.smarthospital.repository.DoctorRepository;
import com.polat.smarthospital.security.AuthenticatedUser;
import com.polat.smarthospital.service.DepartmentService;
import com.polat.smarthospital.service.DoctorService;
import com.polat.smarthospital.service.PatientService;
import com.polat.smarthospital.service.UserManagementService;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

/**
 * Her rolün menüsündeki bütün bağlantıları açar.
 * Her test kendi işlemini geri aldığı için veritabanında kayıt bırakmaz.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class MenuLinkTests {

    private static final String NATIONAL_ID = "99999999970";
    private static final Pattern MENU_LINK = Pattern.compile("class=\"nav-link( active)?\" href=\"([^\"]+)\"");

    private final String tag = "zz" + UUID.randomUUID().toString().substring(0, 8);

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserManagementService userService;
    @Autowired
    private DepartmentService departmentService;
    @Autowired
    private DoctorService doctorService;
    @Autowired
    private DoctorRepository doctorRepository;
    @Autowired
    private PatientService patientService;

    @ParameterizedTest
    @EnumSource(RoleName.class)
    void everyMenuLinkOpensAndIsMarkedActive(RoleName role) throws Exception {
        RequestPostProcessor account = user(new AuthenticatedUser(createAccount(role), tag, "ozet", true,
                List.of(role)));

        List<String> links = links(open(role.getHomePath(), account), false);

        assertThat(links).containsExactlyInAnyOrderElementsOf(expectedLinks(role));
        for (String link : links) {
            if (!"/".equals(link)) {
                assertThat(links(open(link, account), true)).as("%s menüde seçili görünmeli", link)
                        .containsExactly(link);
            }
        }
    }

    private static List<String> expectedLinks(RoleName role) {
        return switch (role) {
            case ADMIN -> List.of("/", "/patients", "/doctors", "/departments", "/appointments",
                    "/appointments/requests",
                    "/admin/schedules", "/admin/medications", "/admin/diagnoses", "/admin/examinations",
                    "/admin/users", "/admin/roles");
            case RECEPTIONIST -> List.of("/", "/patients", "/doctors", "/departments", "/appointments",
                    "/appointments/requests");
            case DOCTOR -> List.of("/", "/doctor/appointments", "/doctor/patients", "/doctor/records",
                    "/doctor/prescriptions");
            case PATIENT -> List.of("/", "/patient/triage", "/patient/appointments", "/patient/records",
                    "/patient/results", "/patient/prescriptions");
        };
    }

    private String open(String path, RequestPostProcessor account) throws Exception {
        return mockMvc.perform(get(path).with(account)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    private static List<String> links(String page, boolean onlyActive) {
        return MENU_LINK.matcher(page).results()
                .filter(result -> !onlyActive || result.group(1) != null)
                .map((MatchResult result) -> result.group(2))
                .toList();
    }

    private Long createAccount(RoleName role) {
        if (role == RoleName.DOCTOR) {
            return createDoctorAccount();
        }
        if (role == RoleName.PATIENT) {
            createPatient();
        }
        UserCreateForm form = new UserCreateForm();
        form.setUsername(tag);
        form.setEmail(tag + "@example.com");
        form.setPassword("deneme-parolasi");
        form.setRole(role);
        form.setNationalId(NATIONAL_ID);
        return userService.create(form);
    }

    private Long createDoctorAccount() {
        DepartmentForm department = new DepartmentForm();
        department.setDepartmentName(tag);
        DoctorCreateForm form = new DoctorCreateForm();
        form.setFirstName("Deneme");
        form.setLastName("Doktor");
        form.setDepartmentId(departmentService.create(department));
        form.setSpecialization("Deneme");
        form.setUsername(tag);
        form.setEmail(tag + "@example.com");
        form.setTemporaryPassword("deneme-parolasi");
        return doctorRepository.findById(doctorService.create(form)).orElseThrow().getUser().getUserId();
    }

    private void createPatient() {
        PatientForm form = new PatientForm();
        form.setFirstName("Deneme");
        form.setLastName("Hasta");
        form.setNationalId(NATIONAL_ID);
        form.setBirthDate(LocalDate.of(1990, 1, 1));
        form.setGender("Diğer");
        form.setPhone("0500 000 00 00");
        patientService.create(form);
    }
}
