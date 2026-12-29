package com.polat.smarthospital.controller;

import com.polat.smarthospital.dto.TriageCloseForm;
import com.polat.smarthospital.enums.TriageStatus;
import com.polat.smarthospital.security.AuthenticatedUser;
import com.polat.smarthospital.service.TriageService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Danışmanın, kendiliğinden yönlendirilemeyen şikâyetleri değerlendirdiği ekranlar. */
@Controller
@RequestMapping("/appointments/requests")
@RequiredArgsConstructor
public class TriageRequestController {

    private static final String BASE = "/appointments/requests";

    private final TriageService triageService;

    @GetMapping
    public String list(@RequestParam(defaultValue = "Bekliyor") String status,
                       @RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("page", triageService.search(status, page));
        model.addAttribute("status", status);
        model.addAttribute("statuses", TriageStatus.databaseValues());
        return "triage/list";
    }

    @GetMapping("/{id:[0-9]+}")
    public String detail(@PathVariable Long id, Model model) {
        model.addAttribute("item", triageService.getView(id));
        return "triage/detail";
    }

    @PostMapping("/{id:[0-9]+}/close")
    public String close(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                        @Valid TriageCloseForm form, BindingResult binding, RedirectAttributes redirect) {
        FormSupport.run(redirect, binding, "Başvuru kapatıldı.",
                () -> triageService.close(id, form.getNote(), user.getUserId()));
        return "redirect:" + BASE + "/" + id;
    }
}
