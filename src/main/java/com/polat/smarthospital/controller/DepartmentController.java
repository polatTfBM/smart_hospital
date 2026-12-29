package com.polat.smarthospital.controller;

import com.polat.smarthospital.dto.DepartmentForm;
import com.polat.smarthospital.dto.ListQuery;
import com.polat.smarthospital.service.DepartmentService;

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

/** Bölüm listeleme, arama, ekleme, güncelleme ve silme ekranları. */
@Controller
@RequestMapping("/departments")
@RequiredArgsConstructor
public class DepartmentController {

    private final DepartmentService departmentService;

    @GetMapping
    public String list(ListQuery query, Model model) {
        model.addAttribute("query", query);
        model.addAttribute("page", departmentService.search(query));
        return "departments/list";
    }

    @GetMapping("/{id:[0-9]+}")
    public String detail(@PathVariable Long id, Model model) {
        model.addAttribute("department", departmentService.getView(id));
        return "departments/detail";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("form", new DepartmentForm());
        return "departments/form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") DepartmentForm form, BindingResult binding,
                         RedirectAttributes redirect) {
        if (!FormSupport.save(binding, () -> departmentService.create(form))) {
            return "departments/form";
        }
        redirect.addFlashAttribute("successMessage", "Bölüm kaydı eklendi.");
        return "redirect:/departments";
    }

    @GetMapping("/{id:[0-9]+}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("form", departmentService.getForm(id));
        model.addAttribute("id", id);
        return "departments/form";
    }

    @PostMapping("/{id:[0-9]+}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") DepartmentForm form,
                         BindingResult binding, Model model, RedirectAttributes redirect) {
        if (!FormSupport.save(binding, () -> departmentService.update(id, form))) {
            model.addAttribute("id", id);
            return "departments/form";
        }
        redirect.addFlashAttribute("successMessage", "Bölüm kaydı güncellendi.");
        return "redirect:/departments";
    }

    @PostMapping("/{id:[0-9]+}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        FormSupport.delete(redirect, "Bölüm kaydı silindi.", () -> departmentService.delete(id));
        return "redirect:/departments";
    }
}
