package com.polat.smarthospital.controller;

import com.polat.smarthospital.dto.TriageForm;
import com.polat.smarthospital.dto.TriageOutcome;
import com.polat.smarthospital.enums.TriageUrgency;
import com.polat.smarthospital.security.AuthenticatedUser;
import com.polat.smarthospital.service.TriageService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Hastanın şikâyetini yazdığı ve bölüm önerisi aldığı ekran. */
@Controller
@RequestMapping("/patient/triage")
@RequiredArgsConstructor
public class PatientTriageController {

    private static final String BASE = "/patient/triage";

    private final TriageService triageService;

    @GetMapping
    public String form(@AuthenticationPrincipal AuthenticatedUser user, Model model) {
        return showForm(user, model, new TriageForm());
    }

    /** Basit durumda öneriyi gösterir; öneri kayıt oluşturmaz, randevu hastanın onayıyla açılır. */
    @PostMapping
    public String submit(@AuthenticationPrincipal AuthenticatedUser user,
                         @Valid @ModelAttribute("form") TriageForm form, BindingResult binding, Model model,
                         RedirectAttributes redirect) {
        TriageOutcome[] outcome = new TriageOutcome[1];
        if (!FormSupport.save(binding, () -> outcome[0] = triageService.submit(user.getUserId(), form))) {
            return showForm(user, model, form);
        }
        if (outcome[0].forwarded()) {
            return redirectForwarded(outcome[0], redirect);
        }
        model.addAttribute("assessment", outcome[0].assessment());
        model.addAttribute("suggestion", outcome[0].suggestion());
        return "patient/triage-result";
    }

    @PostMapping("/forward")
    public String forward(@AuthenticationPrincipal AuthenticatedUser user,
                          @Valid @ModelAttribute("form") TriageForm form, BindingResult binding, Model model,
                          RedirectAttributes redirect) {
        TriageOutcome[] outcome = new TriageOutcome[1];
        if (!FormSupport.save(binding, () -> outcome[0] = triageService.forwardByChoice(user.getUserId(), form))) {
            return showForm(user, model, form);
        }
        return redirectForwarded(outcome[0], redirect);
    }

    @PostMapping("/withdraw")
    public String withdraw(@AuthenticationPrincipal AuthenticatedUser user, RedirectAttributes redirect) {
        FormSupport.run(redirect, "Başvurunuz geri çekildi.", () -> triageService.withdraw(user.getUserId()));
        return "redirect:" + BASE;
    }

    private static String redirectForwarded(TriageOutcome outcome, RedirectAttributes redirect) {
        if (outcome.assessment().urgency() != TriageUrgency.EMERGENCY) {
            redirect.addFlashAttribute("successMessage", "Şikâyetiniz danışmaya iletildi.");
        }
        return "redirect:" + BASE;
    }

    private String showForm(AuthenticatedUser user, Model model, TriageForm form) {
        model.addAttribute("form", form);
        model.addAttribute("requests", triageService.getForPatient(user.getUserId()));
        return "patient/triage";
    }
}
