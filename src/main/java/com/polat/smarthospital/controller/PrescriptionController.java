package com.polat.smarthospital.controller;

import com.polat.smarthospital.dto.ListQuery;
import com.polat.smarthospital.dto.PrescriptionForm;
import com.polat.smarthospital.dto.PrescriptionItemForm;
import com.polat.smarthospital.security.AuthenticatedUser;
import com.polat.smarthospital.service.MedicalRecordService;
import com.polat.smarthospital.service.MedicationService;
import com.polat.smarthospital.service.PrescriptionService;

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

/** Doktorun reçete ekranları. */
@Controller
@RequestMapping("/doctor")
@RequiredArgsConstructor
public class PrescriptionController {

    private final PrescriptionService prescriptionService;
    private final MedicationService medicationService;
    private final MedicalRecordService medicalRecordService;

    @GetMapping("/prescriptions")
    public String list(@AuthenticationPrincipal AuthenticatedUser user, ListQuery query,
                       @RequestParam(required = false) String sort, Model model) {
        ListQuery sorted = query.newestFirst(sort);
        model.addAttribute("query", sorted);
        model.addAttribute("page", prescriptionService.searchForDoctor(user.getUserId(), sorted));
        model.addAttribute("basePath", "/doctor/prescriptions");
        return "prescriptions/list";
    }

    @GetMapping("/prescriptions/{id:[0-9]+}")
    public String detail(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id, Model model) {
        model.addAttribute("item", prescriptionService.getForDoctor(user.getUserId(), id));
        model.addAttribute("basePath", "/doctor/prescriptions");
        return "prescriptions/detail";
    }

    @GetMapping("/records/{recordId:[0-9]+}/prescriptions/new")
    public String createForm(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long recordId,
                             Model model) {
        PrescriptionForm form = new PrescriptionForm();
        form.getItems().add(new PrescriptionItemForm());
        model.addAttribute("form", form);
        return showForm(user, recordId, model);
    }

    @PostMapping("/records/{recordId:[0-9]+}/prescriptions")
    public String create(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long recordId,
                         @Valid @ModelAttribute("form") PrescriptionForm form, BindingResult binding, Model model,
                         RedirectAttributes redirect) {
        Long[] prescriptionId = new Long[1];
        if (!FormSupport.save(binding,
                () -> prescriptionId[0] = prescriptionService.create(user.getUserId(), recordId, form))) {
            return showForm(user, recordId, model);
        }
        redirect.addFlashAttribute("successMessage", "Reçete oluşturuldu.");
        return "redirect:/doctor/prescriptions/" + prescriptionId[0];
    }

    private String showForm(AuthenticatedUser user, Long recordId, Model model) {
        model.addAttribute("record", medicalRecordService.getForDoctor(user.getUserId(), recordId).summary());
        model.addAttribute("medications", medicationService.findAll());
        return "prescriptions/form";
    }
}
