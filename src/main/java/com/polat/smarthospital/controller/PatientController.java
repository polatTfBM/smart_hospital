package com.polat.smarthospital.controller;

import com.polat.smarthospital.dto.PatientForm;
import com.polat.smarthospital.dto.ListQuery;
import com.polat.smarthospital.exception.FieldConflictException;
import com.polat.smarthospital.security.AuthenticatedUser;
import com.polat.smarthospital.service.PatientActivationService;
import com.polat.smarthospital.service.PatientService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/** Hasta listeleme, arama, ekleme, güncelleme ve silme ekranları. */
@Slf4j
@Controller
@RequestMapping("/patients")
@RequiredArgsConstructor
public class PatientController {

    private final PatientService patientService;
    private final PatientActivationService activationService;

    @GetMapping
    public String list(ListQuery query, Model model) {
        model.addAttribute("query", query);
        model.addAttribute("page", patientService.search(query));
        return "patients/list";
    }

    @GetMapping("/{id:[0-9]+}")
    public String detail(@PathVariable Long id, Model model) {
        model.addAttribute("patient", patientService.getView(id));
        model.addAttribute("account", activationService.getAccount(id));
        model.addAttribute("activationUrl",
                ServletUriComponentsBuilder.fromCurrentContextPath().path("/activate").toUriString());
        return "patients/detail";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("form", new PatientForm());
        return "patients/form";
    }

    /** Hastayı ekler, ardından etkinleştirme kodunu üretip hastanın detay sayfasında bir kez gösterir. */
    @PostMapping
    public String create(@AuthenticationPrincipal AuthenticatedUser user,
                         @Valid @ModelAttribute("form") PatientForm form, BindingResult binding,
                         RedirectAttributes redirect) {
        Long[] id = new Long[1];
        if (!FormSupport.save(binding, () -> id[0] = patientService.create(form))) {
            return "patients/form";
        }
        redirect.addFlashAttribute("patientAdded", true);
        try {
            redirect.addFlashAttribute("activationCode", activationService.createCode(id[0], user.getUserId()));
        } catch (RuntimeException exception) {
            // Hasta kaydı kesinleşti; kod hatası onu geri almaz ve detay sayfasından yeniden denenebilir.
            log.warn("Hasta eklendi, etkinleştirme kodu oluşturulamadı: {}", exception.getClass().getName());
        }
        return "redirect:/patients/" + id[0];
    }

    @GetMapping("/{id:[0-9]+}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("form", patientService.getForm(id));
        model.addAttribute("id", id);
        return "patients/form";
    }

    @PostMapping("/{id:[0-9]+}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") PatientForm form,
                         BindingResult binding, Model model, RedirectAttributes redirect) {
        if (!FormSupport.save(binding, () -> patientService.update(id, form))) {
            model.addAttribute("id", id);
            return "patients/form";
        }
        redirect.addFlashAttribute("successMessage", "Hasta kaydı güncellendi.");
        return "redirect:/patients";
    }

    /** Kodun düz hali adrese yazılmaz; yönlendirmeden sonraki sayfada bir kez gösterilir. */
    @PostMapping("/{id:[0-9]+}/activation-code")
    public String createActivationCode(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                                       RedirectAttributes redirect) {
        try {
            redirect.addFlashAttribute("activationCode", activationService.createCode(id, user.getUserId()));
        } catch (FieldConflictException exception) {
            redirect.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/patients/" + id;
    }

    @PostMapping("/{id:[0-9]+}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        FormSupport.delete(redirect, "Hasta kaydı silindi.", () -> patientService.delete(id));
        return "redirect:/patients";
    }
}
