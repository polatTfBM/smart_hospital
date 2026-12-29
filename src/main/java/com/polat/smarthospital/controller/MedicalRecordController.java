package com.polat.smarthospital.controller;

import com.polat.smarthospital.dto.ExaminationResultForm;
import com.polat.smarthospital.dto.ListQuery;
import com.polat.smarthospital.dto.MedicalRecordForm;
import com.polat.smarthospital.dto.RecordDiagnosisForm;
import com.polat.smarthospital.security.AuthenticatedUser;
import com.polat.smarthospital.service.DiagnosisService;
import com.polat.smarthospital.service.ExaminationService;
import com.polat.smarthospital.service.MedicalRecordService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Doktorun muayene kayıtları, tanılar, tetkik sonuçları ve hasta geçmişi. */
@Controller
@RequestMapping("/doctor")
@RequiredArgsConstructor
public class MedicalRecordController {

    private final MedicalRecordService medicalRecordService;
    private final DiagnosisService diagnosisService;
    private final ExaminationService examinationService;

    @GetMapping("/records")
    public String list(@AuthenticationPrincipal AuthenticatedUser user, ListQuery query,
                       @RequestParam(required = false) String sort, Model model) {
        ListQuery sorted = query.newestFirst(sort);
        model.addAttribute("query", sorted);
        model.addAttribute("page", medicalRecordService.searchForDoctor(user.getUserId(), sorted));
        return "examinations/list";
    }

    /** diagnosisQuery, tanı seçim kutusunu kod veya ada göre daraltır. */
    @GetMapping("/records/{id:[0-9]+}")
    public String detail(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                         @RequestParam(defaultValue = "") String diagnosisQuery, Model model) {
        model.addAttribute("item", medicalRecordService.getForDoctor(user.getUserId(), id));
        model.addAttribute("diagnosisQuery", diagnosisQuery);
        model.addAttribute("diagnoses", diagnosisService.findForSelection(diagnosisQuery));
        model.addAttribute("examinations", examinationService.findAll());
        model.addAttribute("canEdit", true);
        return "examinations/detail";
    }

    @GetMapping("/records/{id:[0-9]+}/edit")
    public String editForm(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id, Model model) {
        model.addAttribute("form", medicalRecordService.getForm(user.getUserId(), id));
        model.addAttribute("id", id);
        return "examinations/form";
    }

    @PostMapping("/records/{id:[0-9]+}")
    public String update(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                         @Valid @ModelAttribute("form") MedicalRecordForm form, BindingResult binding, Model model,
                         RedirectAttributes redirect) {
        if (!FormSupport.save(binding, () -> medicalRecordService.update(user.getUserId(), id, form))) {
            model.addAttribute("id", id);
            return "examinations/form";
        }
        redirect.addFlashAttribute("successMessage", "Muayene kaydı güncellendi.");
        return redirectToRecord(id);
    }

    @PostMapping("/records/{id:[0-9]+}/diagnoses")
    public String addDiagnosis(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                               @Valid RecordDiagnosisForm form, BindingResult binding, RedirectAttributes redirect) {
        FormSupport.run(redirect, binding, "Tanı eklendi.",
                () -> medicalRecordService.addDiagnosis(user.getUserId(), id, form));
        return redirectToRecord(id);
    }

    @PostMapping("/records/{id:[0-9]+}/diagnoses/{diagnosisId:[0-9]+}/delete")
    public String removeDiagnosis(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                                  @PathVariable Long diagnosisId, RedirectAttributes redirect) {
        FormSupport.run(redirect, "Tanı muayeneden çıkarıldı.",
                () -> medicalRecordService.removeDiagnosis(user.getUserId(), id, diagnosisId));
        return redirectToRecord(id);
    }

    @PostMapping("/records/{id:[0-9]+}/results")
    public String addResult(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                            @Valid ExaminationResultForm form, BindingResult binding, RedirectAttributes redirect) {
        FormSupport.run(redirect, binding, "Tetkik sonucu eklendi.",
                () -> medicalRecordService.addResult(user.getUserId(), id, form));
        return redirectToRecord(id);
    }

    @PostMapping("/records/{id:[0-9]+}/results/{resultId:[0-9]+}/delete")
    public String removeResult(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                               @PathVariable Long resultId, RedirectAttributes redirect) {
        FormSupport.run(redirect, "Tetkik sonucu silindi.",
                () -> medicalRecordService.removeResult(user.getUserId(), id, resultId));
        return redirectToRecord(id);
    }

    @GetMapping("/patients")
    public String patients(@AuthenticationPrincipal AuthenticatedUser user, ListQuery query, Model model) {
        model.addAttribute("query", query);
        model.addAttribute("page", medicalRecordService.searchPatientsOfDoctor(user.getUserId(), query));
        return "doctor/patients";
    }

    @GetMapping("/patients/{id:[0-9]+}")
    public String patientHistory(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                                 ListQuery query, Model model) {
        ListQuery newest = query.newestFirst(null);
        model.addAttribute("patient", medicalRecordService.getPatientOfDoctor(user.getUserId(), id));
        model.addAttribute("query", newest);
        model.addAttribute("page", medicalRecordService.getHistory(user.getUserId(), id, newest));
        model.addAttribute("results", medicalRecordService.getResultHistory(user.getUserId(), id,
                new ListQuery(null, null, "date", "desc", 0)));
        return "doctor/patient";
    }

    private static String redirectToRecord(Long id) {
        return "redirect:/doctor/records/" + id;
    }
}
