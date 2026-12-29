package com.polat.smarthospital.controller;

import com.polat.smarthospital.dto.ExaminationForm;
import com.polat.smarthospital.dto.ListQuery;
import com.polat.smarthospital.service.ExaminationService;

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

/** Tetkik kataloğu ekranları; yalnızca yönetici açabilir. */
@Controller
@RequestMapping("/admin/examinations")
@RequiredArgsConstructor
public class ExaminationController {

    private final ExaminationService examinationService;

    @GetMapping
    public String list(ListQuery query, Model model) {
        model.addAttribute("query", query);
        model.addAttribute("page", examinationService.search(query));
        model.addAttribute("filterOptions", examinationService.findFilterOptions());
        return "admin/examinations/list";
    }

    @GetMapping("/{id:[0-9]+}")
    public String detail(@PathVariable Long id, Model model) {
        model.addAttribute("item", examinationService.get(id));
        return "admin/examinations/detail";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("form", new ExaminationForm());
        return "admin/examinations/form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") ExaminationForm form, BindingResult binding,
                         RedirectAttributes redirect) {
        if (!FormSupport.save(binding, () -> examinationService.create(form))) {
            return "admin/examinations/form";
        }
        redirect.addFlashAttribute("successMessage", "Tetkik kaydı eklendi.");
        return "redirect:/admin/examinations";
    }

    @GetMapping("/{id:[0-9]+}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("form", examinationService.getForm(id));
        model.addAttribute("id", id);
        return "admin/examinations/form";
    }

    @PostMapping("/{id:[0-9]+}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") ExaminationForm form,
                         BindingResult binding, Model model, RedirectAttributes redirect) {
        if (!FormSupport.save(binding, () -> examinationService.update(id, form))) {
            model.addAttribute("id", id);
            return "admin/examinations/form";
        }
        redirect.addFlashAttribute("successMessage", "Tetkik kaydı güncellendi.");
        return "redirect:/admin/examinations";
    }

    @PostMapping("/{id:[0-9]+}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        FormSupport.delete(redirect, "Tetkik kaydı silindi.", () -> examinationService.delete(id));
        return "redirect:/admin/examinations";
    }
}
