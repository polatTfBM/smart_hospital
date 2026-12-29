package com.polat.smarthospital.controller;

import com.polat.smarthospital.dto.DashboardView;
import com.polat.smarthospital.enums.RoleName;
import com.polat.smarthospital.security.AuthenticatedUser;
import com.polat.smarthospital.service.DashboardService;

import java.util.Arrays;

import lombok.RequiredArgsConstructor;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** Kullanıcıyı rolünün ana sayfasına götürür ve o rolün özetini gösterir. */
@Controller
@RequiredArgsConstructor
public class HomeController {

    private final DashboardService dashboardService;

    @GetMapping("/")
    public String redirectToRoleHome(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return Arrays.stream(RoleName.values())
                .filter(role -> hasRole(currentUser, role))
                .findFirst()
                .map(role -> "redirect:" + role.getHomePath())
                .orElseThrow(() -> new AccessDeniedException("Hesaba tanımlı bir rol yok."));
    }

    @GetMapping("/admin")
    public String showAdminHome(Model model) {
        return showHome(model, RoleName.ADMIN, dashboardService.getForAdmin());
    }

    @GetMapping("/doctor")
    public String showDoctorHome(@AuthenticationPrincipal AuthenticatedUser currentUser, Model model) {
        return showHome(model, RoleName.DOCTOR, dashboardService.getForDoctor(currentUser.getUserId()));
    }

    @GetMapping("/receptionist")
    public String showReceptionistHome(Model model) {
        return showHome(model, RoleName.RECEPTIONIST, dashboardService.getForReceptionist());
    }

    @GetMapping("/patient")
    public String showPatientHome(@AuthenticationPrincipal AuthenticatedUser currentUser, Model model) {
        return showHome(model, RoleName.PATIENT, dashboardService.getForPatient(currentUser.getUserId()));
    }

    private String showHome(Model model, RoleName role, DashboardView dashboard) {
        model.addAttribute("role", role);
        model.addAttribute("dashboard", dashboard);
        return "home/index";
    }

    private boolean hasRole(AuthenticatedUser user, RoleName role) {
        return user.getAuthorities().stream()
                .anyMatch(authority -> role.getAuthority().equals(authority.getAuthority()));
    }
}
