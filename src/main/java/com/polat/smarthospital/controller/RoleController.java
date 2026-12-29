package com.polat.smarthospital.controller;

import com.polat.smarthospital.service.UserManagementService;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** Rollerin salt okunur listesi; yetkiler koda bağlı olduğu için rol eklenmez ve silinmez. */
@Controller
@RequiredArgsConstructor
public class RoleController {

    private final UserManagementService userService;

    @GetMapping("/admin/roles")
    public String list(Model model) {
        model.addAttribute("roles", userService.getRoles());
        return "admin/roles/list";
    }
}
