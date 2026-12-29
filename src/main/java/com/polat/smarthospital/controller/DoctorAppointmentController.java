package com.polat.smarthospital.controller;

import java.time.LocalDate;
import java.util.Optional;

import com.polat.smarthospital.dto.AppointmentQuery;
import com.polat.smarthospital.dto.MedicalRecordForm;
import com.polat.smarthospital.security.AuthenticatedUser;
import com.polat.smarthospital.service.AppointmentBookingService;
import com.polat.smarthospital.service.AppointmentService;
import com.polat.smarthospital.service.MedicalRecordService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.format.annotation.DateTimeFormat;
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

/** Doktorun kendi randevuları ve randevudan muayene başlatma. */
@Controller
@RequestMapping("/doctor/appointments")
@RequiredArgsConstructor
public class DoctorAppointmentController {

    private static final String BASE = "/doctor/appointments";

    private final AppointmentService appointmentService;
    private final AppointmentBookingService bookingService;
    private final MedicalRecordService medicalRecordService;

    @GetMapping
    public String list(@AuthenticationPrincipal AuthenticatedUser user,
                       @ModelAttribute("query") AppointmentQuery query, BindingResult ignored, Model model) {
        model.addAttribute("page", appointmentService.searchForDoctor(user.getUserId(), query));
        model.addAttribute("priorities", bookingService.priorities());
        model.addAttribute("statuses", bookingService.statuses());
        model.addAttribute("basePath", BASE);
        return "doctor/appointments";
    }

    @GetMapping("/calendar")
    public String calendar(@AuthenticationPrincipal AuthenticatedUser user,
                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate day,
                           Model model) {
        LocalDate shown = day == null ? appointmentService.today() : day;
        model.addAttribute("day", shown);
        model.addAttribute("days", appointmentService.getWeekForDoctor(user.getUserId(), shown));
        model.addAttribute("basePath", BASE);
        return "appointments/calendar";
    }

    @GetMapping("/{id:[0-9]+}")
    public String detail(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id, Model model) {
        model.addAttribute("item", appointmentService.getForDoctor(user.getUserId(), id));
        model.addAttribute("basePath", BASE);
        return "appointments/detail";
    }

    /** Muayenesi yapılmış randevuda kaydı, yapılmamışta yeni muayene formunu açar. */
    @GetMapping("/{id:[0-9]+}/record")
    public String recordForm(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id, Model model) {
        Optional<Long> recordId = medicalRecordService.findIdByAppointment(user.getUserId(), id);
        if (recordId.isPresent()) {
            return "redirect:/doctor/records/" + recordId.get();
        }
        model.addAttribute("form", new MedicalRecordForm());
        return showRecordForm(user, id, model);
    }

    @PostMapping("/{id:[0-9]+}/record")
    public String createRecord(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                               @Valid @ModelAttribute("form") MedicalRecordForm form, BindingResult binding,
                               Model model, RedirectAttributes redirect) {
        Long[] recordId = new Long[1];
        if (!FormSupport.save(binding,
                () -> recordId[0] = medicalRecordService.create(user.getUserId(), id, form))) {
            return showRecordForm(user, id, model);
        }
        redirect.addFlashAttribute("successMessage", "Muayene kaydedildi, randevu tamamlandı.");
        return "redirect:/doctor/records/" + recordId[0];
    }

    private String showRecordForm(AuthenticatedUser user, Long id, Model model) {
        model.addAttribute("appointment", appointmentService.getForDoctor(user.getUserId(), id));
        return "examinations/form";
    }
}
