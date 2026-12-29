package com.polat.smarthospital.controller;

import java.util.List;

import com.polat.smarthospital.dto.ListQuery;
import com.polat.smarthospital.dto.ScheduleForm;
import com.polat.smarthospital.dto.SelectOption;
import com.polat.smarthospital.service.DoctorScheduleService;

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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Doktor çalışma saatleri ekranları; yalnızca yönetici açabilir. */
@Controller
@RequestMapping("/admin/schedules")
@RequiredArgsConstructor
public class DoctorScheduleController {

    private final DoctorScheduleService scheduleService;

    /** Filtre ve form seçim kutusundaki doktorlar. */
    @ModelAttribute("doctors")
    List<SelectOption> doctors() {
        return scheduleService.findDoctors();
    }

    @GetMapping
    public String list(ListQuery query, @RequestParam(required = false) String sort, Model model) {
        ListQuery sorted = query.newestFirst(sort);
        model.addAttribute("query", sorted);
        model.addAttribute("page", scheduleService.search(sorted));
        return "admin/schedules/list";
    }

    @GetMapping("/{id:[0-9]+}")
    public String detail(@PathVariable Long id, Model model) {
        model.addAttribute("item", scheduleService.getView(id));
        return "admin/schedules/detail";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("form", new ScheduleForm());
        return "admin/schedules/form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") ScheduleForm form, BindingResult binding,
                         RedirectAttributes redirect) {
        if (!FormSupport.save(binding, () -> scheduleService.create(form))) {
            return "admin/schedules/form";
        }
        redirect.addFlashAttribute("successMessage", "Çalışma aralığı eklendi.");
        return "redirect:/admin/schedules";
    }

    @GetMapping("/{id:[0-9]+}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("form", scheduleService.getForm(id));
        model.addAttribute("id", id);
        return "admin/schedules/form";
    }

    @PostMapping("/{id:[0-9]+}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") ScheduleForm form,
                         BindingResult binding, Model model, RedirectAttributes redirect) {
        if (!FormSupport.save(binding, () -> scheduleService.update(id, form))) {
            model.addAttribute("id", id);
            return "admin/schedules/form";
        }
        redirect.addFlashAttribute("successMessage", "Çalışma aralığı güncellendi.");
        return "redirect:/admin/schedules";
    }

    @PostMapping("/{id:[0-9]+}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        FormSupport.delete(redirect, "Çalışma aralığı silindi.", () -> scheduleService.delete(id));
        return "redirect:/admin/schedules";
    }
}
