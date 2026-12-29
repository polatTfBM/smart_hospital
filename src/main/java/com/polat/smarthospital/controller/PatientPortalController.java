package com.polat.smarthospital.controller;

import com.polat.smarthospital.dto.AppointmentForm;
import com.polat.smarthospital.dto.AppointmentQuery;
import com.polat.smarthospital.dto.BookingSelection;
import com.polat.smarthospital.dto.ListQuery;
import com.polat.smarthospital.dto.MedicationLogForm;
import com.polat.smarthospital.enums.MedicationLogStatus;
import com.polat.smarthospital.security.AuthenticatedUser;
import com.polat.smarthospital.service.AccountLinkService;
import com.polat.smarthospital.service.AppointmentBookingService;
import com.polat.smarthospital.service.AppointmentService;
import com.polat.smarthospital.service.MedicalRecordService;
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

/** Hastanın kendi randevuları, muayeneleri, tetkik sonuçları ve reçeteleri. */
@Controller
@RequestMapping("/patient")
@RequiredArgsConstructor
public class PatientPortalController {

    private static final String APPOINTMENTS = "/patient/appointments";
    private static final String PRESCRIPTIONS = "/patient/prescriptions";

    private final AppointmentService appointmentService;
    private final AppointmentBookingService bookingService;
    private final MedicalRecordService medicalRecordService;
    private final PrescriptionService prescriptionService;
    private final AccountLinkService accountLinkService;

    @GetMapping("/appointments")
    public String appointments(@AuthenticationPrincipal AuthenticatedUser user,
                               @ModelAttribute("query") AppointmentQuery query, BindingResult ignored, Model model) {
        model.addAttribute("page", appointmentService.searchForPatient(user.getUserId(), query));
        model.addAttribute("statuses", bookingService.statuses());
        model.addAttribute("basePath", APPOINTMENTS);
        return "patient/appointments";
    }

    @GetMapping("/appointments/{id:[0-9]+}")
    public String appointment(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id, Model model) {
        model.addAttribute("item", appointmentService.getForPatient(user.getUserId(), id));
        model.addAttribute("basePath", APPOINTMENTS);
        return "appointments/detail";
    }

    @GetMapping("/appointments/new")
    public String bookingForm(@AuthenticationPrincipal AuthenticatedUser user,
                              @ModelAttribute("selection") BookingSelection selection, BindingResult ignored,
                              Model model) {
        return showBookingForm(user, model, selection, new AppointmentForm());
    }

    @PostMapping("/appointments")
    public String book(@AuthenticationPrincipal AuthenticatedUser user,
                       @Valid @ModelAttribute("form") AppointmentForm form, BindingResult binding, Model model,
                       RedirectAttributes redirect) {
        if (!FormSupport.save(binding, () -> appointmentService.bookForPatient(user.getUserId(), form))) {
            return showBookingForm(user, model, BookingSelection.from(form), form);
        }
        redirect.addFlashAttribute("successMessage", "Randevunuz oluşturuldu.");
        return "redirect:" + APPOINTMENTS;
    }

    @PostMapping("/appointments/{id:[0-9]+}/cancel")
    public String cancel(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                         RedirectAttributes redirect) {
        FormSupport.run(redirect, "Randevunuz iptal edildi.",
                () -> appointmentService.cancelForPatient(user.getUserId(), id));
        return "redirect:" + APPOINTMENTS;
    }

    @GetMapping("/records")
    public String records(@AuthenticationPrincipal AuthenticatedUser user, ListQuery query,
                          @RequestParam(required = false) String sort, Model model) {
        ListQuery sorted = query.newestFirst(sort);
        model.addAttribute("query", sorted);
        model.addAttribute("page", medicalRecordService.searchForPatient(user.getUserId(), sorted));
        return "patient/records";
    }

    @GetMapping("/records/{id:[0-9]+}")
    public String record(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id, Model model) {
        model.addAttribute("item", medicalRecordService.getForPatient(user.getUserId(), id));
        model.addAttribute("canEdit", false);
        return "examinations/detail";
    }

    @GetMapping("/results")
    public String results(@AuthenticationPrincipal AuthenticatedUser user, ListQuery query,
                          @RequestParam(required = false) String sort, Model model) {
        ListQuery sorted = query.newestFirst(sort);
        model.addAttribute("query", sorted);
        model.addAttribute("page", medicalRecordService.searchResultsForPatient(user.getUserId(), sorted));
        return "patient/results";
    }

    @GetMapping("/prescriptions")
    public String prescriptions(@AuthenticationPrincipal AuthenticatedUser user, ListQuery query,
                                @RequestParam(required = false) String sort, Model model) {
        ListQuery sorted = query.newestFirst(sort);
        model.addAttribute("query", sorted);
        model.addAttribute("page", prescriptionService.searchForPatient(user.getUserId(), sorted));
        model.addAttribute("basePath", PRESCRIPTIONS);
        return "prescriptions/list";
    }

    @GetMapping("/prescriptions/{id:[0-9]+}")
    public String prescription(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id, Model model) {
        model.addAttribute("item", prescriptionService.getForPatient(user.getUserId(), id));
        model.addAttribute("logStatuses", MedicationLogStatus.databaseValues());
        model.addAttribute("basePath", PRESCRIPTIONS);
        return "prescriptions/detail";
    }

    @PostMapping("/prescriptions/{id:[0-9]+}/logs")
    public String logUsage(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable Long id,
                           @Valid MedicationLogForm form, BindingResult binding, RedirectAttributes redirect) {
        FormSupport.run(redirect, binding, "İlaç kullanımı kaydedildi.",
                () -> prescriptionService.logUsage(user.getUserId(), id, form));
        return "redirect:" + PRESCRIPTIONS + "/" + id;
    }

    private String showBookingForm(AuthenticatedUser user, Model model, BookingSelection selection,
                                   AppointmentForm form) {
        selection.setPatientId(accountLinkService.requirePatientId(user.getUserId()));
        selection.setPatientSearch("");
        selection.setRequestId(null);
        model.addAttribute("options", bookingService.prepare(selection, null));
        model.addAttribute("selection", selection);
        model.addAttribute("form", form);
        model.addAttribute("id", null);
        model.addAttribute("staff", false);
        model.addAttribute("basePath", APPOINTMENTS);
        return "appointments/form";
    }
}
