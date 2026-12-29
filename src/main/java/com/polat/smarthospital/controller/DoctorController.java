package com.polat.smarthospital.controller;

import java.util.List;

import com.polat.smarthospital.dto.DoctorCreateForm;
import com.polat.smarthospital.dto.DoctorForm;
import com.polat.smarthospital.dto.ListQuery;
import com.polat.smarthospital.entity.Department;
import com.polat.smarthospital.service.DepartmentService;
import com.polat.smarthospital.service.DoctorService;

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

/** Doktor listeleme, arama, ekleme, güncelleme ve silme ekranları. */
@Controller
@RequestMapping("/doctors")
@RequiredArgsConstructor
public class DoctorController {

    private final DoctorService doctorService;
    private final DepartmentService departmentService;

    /** Filtre ve form seçim kutusundaki bölümler. */
    @ModelAttribute("departments")
    List<Department> departments() {
        return departmentService.findAll();
    }

    @GetMapping
    public String list(ListQuery query, Model model) {
        model.addAttribute("query", query);
        model.addAttribute("page", doctorService.search(query));
        return "doctors/list";
    }

    @GetMapping("/{id:[0-9]+}")
    public String detail(@PathVariable Long id, Model model) {
        model.addAttribute("doctor", doctorService.getView(id));
        return "doctors/detail";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("form", new DoctorCreateForm());
        return "doctors/form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") DoctorCreateForm form, BindingResult binding,
                         RedirectAttributes redirect) {
        if (!FormSupport.save(binding, () -> doctorService.create(form))) {
            return "doctors/form";
        }
        redirect.addFlashAttribute("successMessage", "Doktor kaydı eklendi.");
        return "redirect:/doctors";
    }

    @GetMapping("/{id:[0-9]+}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("form", doctorService.getForm(id));
        model.addAttribute("id", id);
        return "doctors/form";
    }

    @PostMapping("/{id:[0-9]+}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") DoctorForm form,
                         BindingResult binding, Model model, RedirectAttributes redirect) {
        if (!FormSupport.save(binding, () -> doctorService.update(id, form))) {
            model.addAttribute("id", id);
            return "doctors/form";
        }
        redirect.addFlashAttribute("successMessage", "Doktor kaydı güncellendi.");
        return "redirect:/doctors";
    }

    @PostMapping("/{id:[0-9]+}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        FormSupport.delete(redirect, "Doktor kaydı silindi.", () -> doctorService.delete(id));
        return "redirect:/doctors";
    }
}
