package com.polat.smarthospital.controller;

import com.polat.smarthospital.dto.MedicationForm;
import com.polat.smarthospital.dto.ListQuery;
import com.polat.smarthospital.service.MedicationService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** İlaç kataloğu ekranları; yalnızca yönetici açabilir. */
@Controller
@RequestMapping("/admin/medications")
@RequiredArgsConstructor
public class MedicationController {

    private final MedicationService medicationService;

    @GetMapping
    public String list(ListQuery query, Model model) {
        model.addAttribute("query", query);
        model.addAttribute("page", medicationService.search(query));
        model.addAttribute("filterOptions", medicationService.findFilterOptions());
        return "admin/medications/list";
    }

    @GetMapping("/{id:[0-9]+}")
    public String detail(@PathVariable Long id, Model model) {
        model.addAttribute("item", medicationService.get(id));
        return "admin/medications/detail";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("form", new MedicationForm());
        return "admin/medications/form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") MedicationForm form, BindingResult binding,
                         RedirectAttributes redirect) {
        if (!FormSupport.save(binding, () -> medicationService.create(form))) {
            return "admin/medications/form";
        }
        redirect.addFlashAttribute("successMessage", "İlaç kaydı eklendi.");
        return "redirect:/admin/medications";
    }

    @GetMapping("/{id:[0-9]+}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("form", medicationService.getForm(id));
        model.addAttribute("id", id);
        return "admin/medications/form";
    }

    @PostMapping("/{id:[0-9]+}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") MedicationForm form,
                         BindingResult binding, Model model, RedirectAttributes redirect) {
        if (!FormSupport.save(binding, () -> medicationService.update(id, form))) {
            model.addAttribute("id", id);
            return "admin/medications/form";
        }
        redirect.addFlashAttribute("successMessage", "İlaç kaydı güncellendi.");
        return "redirect:/admin/medications";
    }

    @PostMapping("/{id:[0-9]+}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        FormSupport.delete(redirect, "İlaç kaydı silindi.", () -> medicationService.delete(id));
        return "redirect:/admin/medications";
    }
}
