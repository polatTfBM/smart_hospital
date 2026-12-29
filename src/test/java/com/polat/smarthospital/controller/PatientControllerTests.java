package com.polat.smarthospital.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.polat.smarthospital.dto.PatientAccountView;
import com.polat.smarthospital.dto.PatientView;
import com.polat.smarthospital.enums.PatientAccountStatus;
import com.polat.smarthospital.enums.RoleName;
import com.polat.smarthospital.exception.FieldConflictException;
import com.polat.smarthospital.exception.RecordInUseException;
import com.polat.smarthospital.security.AuthenticatedUser;
import com.polat.smarthospital.service.PatientActivationService;
import com.polat.smarthospital.service.PatientService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.data.domain.PageImpl;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.web.servlet.FlashMap;

/** Hasta ekranlarını veritabanı olmadan dener. */
@WebMvcTest(PatientController.class)
class PatientControllerTests {

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private PatientService patientService;
    @MockitoBean
    private PatientActivationService activationService;

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminSeesDeleteButton() throws Exception {
        givenOnePatient();
        mockMvc.perform(get("/patients")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Deneme Hasta")))
                .andExpect(content().string(containsString("/patients/1/delete")));
    }

    @Test
    @WithMockUser(roles = "RECEPTIONIST")
    void receptionistDoesNotSeeDeleteButton() throws Exception {
        givenOnePatient();
        mockMvc.perform(get("/patients")).andExpect(status().isOk())
                .andExpect(content().string(containsString("/patients/1/edit")))
                .andExpect(content().string(not(containsString("/patients/1/delete"))));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void invalidFormIsNotSaved() throws Exception {
        mockMvc.perform(post("/patients").with(csrf()).param("nationalId", "123"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("T.C. kimlik no 11 rakam olmalıdır.")));
        verify(patientService, never()).create(any());
        verify(activationService, never()).createCode(any(), any());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void conflictIsShownOnField() throws Exception {
        when(patientService.create(any())).thenThrow(new FieldConflictException("nationalId", "Kayıt var."));
        mockMvc.perform(validForm()).andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", "nationalId"));
    }

    @ParameterizedTest
    @EnumSource(value = RoleName.class, names = {"ADMIN", "RECEPTIONIST"})
    void newPatientGetsCodeOnDetailPage(RoleName role) throws Exception {
        when(patientService.create(any())).thenReturn(7L);
        when(activationService.createCode(7L, 3L)).thenReturn("ABCDE-FGH23");
        mockMvc.perform(validForm().with(staff(role))).andExpect(redirectedUrl("/patients/7"))
                .andExpect(flash().attribute("activationCode", "ABCDE-FGH23"))
                .andExpect(flash().attribute("patientAdded", true));
    }

    @Test
    void codeFailureKeepsThePatientAndIsExplained() throws Exception {
        givenDetail();
        when(patientService.create(any())).thenReturn(7L);
        when(activationService.createCode(any(), any())).thenThrow(new QueryTimeoutException("gizli ayrinti"));
        FlashMap flash = mockMvc.perform(validForm().with(staff(RoleName.RECEPTIONIST)))
                .andExpect(redirectedUrl("/patients/7")).andReturn().getFlashMap();

        mockMvc.perform(get("/patients/7").with(staff(RoleName.RECEPTIONIST)).flashAttrs(flash))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("etkinleştirme kodu oluşturulamadı")))
                .andExpect(content().string(containsString("/patients/7/activation-code")))
                .andExpect(content().string(not(containsString("gizli ayrinti"))));
        verify(patientService, times(1)).create(any());
    }

    @Test
    void codeIsShownWithInstructions() throws Exception {
        givenDetail();
        mockMvc.perform(get("/patients/7").with(staff(RoleName.RECEPTIONIST))
                        .flashAttr("patientAdded", true).flashAttr("activationCode", "ABCDE-FGH23"))
                .andExpect(content().string(containsString("Hasta eklendi. Bu etkinleştirme kodunu hastaya verin.")))
                .andExpect(content().string(containsString("ABCDE-FGH23")))
                .andExpect(content().string(containsString("http://localhost/activate")))
                .andExpect(content().string(containsString("data-copy-target")));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void blockedDeleteExplainsWhy() throws Exception {
        doThrow(new RecordInUseException("Bu hasta silinemez.")).when(patientService).delete(1L);
        mockMvc.perform(post("/patients/1/delete").with(csrf())).andExpect(redirectedUrl("/patients"))
                .andExpect(flash().attribute("errorMessage", "Bu hasta silinemez."));
    }

    private static RequestPostProcessor staff(RoleName role) {
        return user(new AuthenticatedUser(3L, "gorevli", "ozet", true, List.of(role)));
    }

    private void givenDetail() {
        when(patientService.getView(7L)).thenReturn(new PatientView(7L, "Deneme Hasta", "10000000001",
                LocalDate.of(1990, 1, 1), "Kadın", "0500 000 00 01", null, null, LocalDateTime.of(2026, 1, 1, 9, 0)));
        when(activationService.getAccount(7L))
                .thenReturn(new PatientAccountView(PatientAccountStatus.NO_CODE, null));
    }

    private MockHttpServletRequestBuilder validForm() {
        return post("/patients").with(csrf()).param("firstName", "Deneme").param("lastName", "Hasta")
                .param("nationalId", "10000000001").param("birthDate", "1990-01-01")
                .param("gender", "Kadın").param("phone", "0500 000 00 01");
    }

    private void givenOnePatient() {
        when(patientService.search(any())).thenReturn(new PageImpl<>(List.of(new PatientView(1L, "Deneme Hasta",
                "10000000001", LocalDate.of(1990, 1, 1), "Kadın", "0500 000 00 01", null, null, null))));
    }
}
