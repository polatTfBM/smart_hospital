package com.polat.smarthospital.controller;

import java.time.LocalDate;

import com.polat.smarthospital.dto.AppointmentForm;
import com.polat.smarthospital.dto.AppointmentQuery;
import com.polat.smarthospital.dto.BookingSelection;
import com.polat.smarthospital.dto.TriageRequestView;
import com.polat.smarthospital.security.AuthenticatedUser;
import com.polat.smarthospital.service.AppointmentBookingService;
import com.polat.smarthospital.service.AppointmentService;
import com.polat.smarthospital.service.DepartmentService;
import com.polat.smarthospital.service.DoctorScheduleService;
import com.polat.smarthospital.service.TriageService;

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

/** Yönetici ve resepsiyonistin randevu ekranları. */
@Controller
@RequestMapping("/appointments")
@RequiredArgsConstructor
public class AppointmentController {

    private static final String BASE = "/appointments";

    private final AppointmentService appointmentService;
    private final AppointmentBookingService bookingService;
    private final DepartmentService departmentService;
    private final DoctorScheduleService scheduleService;
    private final TriageService triageService;

    @GetMapping
    public String list(@ModelAttribute("query") AppointmentQuery query, BindingResult ignored, Model model) {
        model.addAttribute("page", appointmentService.search(query));
        model.addAttribute("departments", departmentService.findAll());
        model.addAttribute("doctors", scheduleService.findDoctors());
        model.addAttribute("priorities", bookingService.priorities());
        model.addAttribute("statuses", bookingService.statuses());
        model.addAttribute("pendingRequests", triageService.countPending());
        model.addAttribute("basePath", BASE);
        return "appointments/list";
    }

    @GetMapping("/calendar")
    public String calendar(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate day,
                           @RequestParam(required = false) Long doctorId, Model model) {
        LocalDate shown = day == null ? appointmentService.today() : day;
        model.addAttribute("day", shown);
        model.addAttribute("days", appointmentService.getWeek(shown, doctorId));
        model.addAttribute("doctorId", doctorId);
        model.addAttribute("doctors", scheduleService.findDoctors());
        model.addAttribute("basePath", BASE);
        return "appointments/calendar";
    }

    @GetMapping("/{id:[0-9]+}")
    public String detail(@PathVariable Long id, Model model) {
        model.addAttribute("item", appointmentService.getView(id));
        model.addAttribute("basePath", BASE);
        return "appointments/detail";
    }

    @GetMapping("/new")
    public String createForm(@ModelAttribute("selection") BookingSelection selection, BindingResult ignored,
                             Model model) {
        if (selection.getRequestId() == null) {
            return showForm(model, selection, new AppointmentForm(), null);
        }
        if (!triageService.getView(selection.getRequestId()).pending()) {
            return "redirect:" + BASE + "/requests/" + selection.getRequestId();
        }
        AppointmentForm form = triageService.prepareAppointment(selection.getRequestId());
        return showForm(model, selection, form, null);
    }

    @PostMapping
    public String create(@AuthenticationPrincipal AuthenticatedUser user,
                         @Valid @ModelAttribute("form") AppointmentForm form, BindingResult binding, Model model,
                         RedirectAttributes redirect) {
        if (!FormSupport.save(binding, () -> save(form, user.getUserId()))) {
            return showForm(model, BookingSelection.from(form), form, null);
        }
        redirect.addFlashAttribute("successMessage", "Randevu oluşturuldu.");
        return "redirect:" + BASE + (form.getRequestId() == null ? "" : "/requests");
    }

    /** İlk açılışta randevunun kendi bilgileri, seçim değişince adresteki seçimler gösterilir. */
    @GetMapping("/{id:[0-9]+}/edit")
    public String editForm(@PathVariable Long id, @ModelAttribute("selection") BookingSelection selection,
                           BindingResult ignored, Model model, RedirectAttributes redirect) {
        if (!appointmentService.getView(id).open()) {
            redirect.addFlashAttribute("errorMessage", "Tamamlanmış veya iptal edilmiş randevu değiştirilemez.");
            return "redirect:" + BASE + "/" + id;
        }
        AppointmentForm form = appointmentService.getForm(id);
        BookingSelection shown = selection.getDepartmentId() == null ? BookingSelection.from(form) : selection;
        shown.setPatientId(form.getPatientId());
        return showForm(model, shown, form, id);
    }

    @PostMapping("/{id:[0-9]+}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") AppointmentForm form,
                         BindingResult binding, Model model, RedirectAttributes redirect) {
        if (!FormSupport.save(binding, () -> appointmentService.update(id, form))) {
            BookingSelection selection = BookingSelection.from(form);
            selection.setPatientId(appointmentService.getView(id).patientId());
            return showForm(model, selection, form, id);
        }
        redirect.addFlashAttribute("successMessage", "Randevu güncellendi.");
        return "redirect:" + BASE + "/" + id;
    }

    @PostMapping("/{id:[0-9]+}/cancel")
    public String cancel(@PathVariable Long id, RedirectAttributes redirect) {
        FormSupport.run(redirect, "Randevu iptal edildi.", () -> appointmentService.cancel(id));
        return "redirect:" + BASE;
    }

    @PostMapping("/{id:[0-9]+}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        FormSupport.delete(redirect, "Randevu kaydı silindi.", () -> appointmentService.delete(id));
        return "redirect:" + BASE;
    }

    /** Başvurudan açılan randevu, başvuruyu da sonuçlandırır. */
    private void save(AppointmentForm form, Long staffId) {
        if (form.getRequestId() == null) {
            appointmentService.book(form);
        } else {
            triageService.route(form.getRequestId(), form, staffId);
        }
    }

    private String showForm(Model model, BookingSelection selection, AppointmentForm form, Long id) {
        if (id != null) {
            selection.setRequestId(null);
        }
        if (selection.getRequestId() != null) {
            TriageRequestView request = triageService.getView(selection.getRequestId());
            selection.setPatientId(request.patientId());
            model.addAttribute("triage", request);
        }
        model.addAttribute("options", bookingService.prepare(selection, id));
        model.addAttribute("selection", selection);
        model.addAttribute("form", form);
        model.addAttribute("id", id);
        model.addAttribute("staff", true);
        model.addAttribute("basePath", BASE);
        return "appointments/form";
    }
}
