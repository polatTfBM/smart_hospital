package com.polat.smarthospital.controller;

import com.polat.smarthospital.security.AuthenticatedUser;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Giriş ekranı; giriş isteğini Spring Security karşılar. */
@Controller
public class LoginController {

    @GetMapping("/login")
    public String showLogin(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return currentUser == null ? "auth/login" : "redirect:/";
    }
}
