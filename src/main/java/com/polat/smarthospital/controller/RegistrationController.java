package com.polat.smarthospital.controller;

import java.util.Objects;

import com.polat.smarthospital.dto.PatientRegistrationForm;
import com.polat.smarthospital.exception.DuplicateAccountException;
import com.polat.smarthospital.exception.RegistrationRejectedException;
import com.polat.smarthospital.security.AuthenticatedUser;
import com.polat.smarthospital.service.PatientRegistrationService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.UncategorizedDataAccessException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/** Hastaların giriş yapmadan kendi hesabını açtığı ekran. */
@Controller
@RequestMapping("/register")
@RequiredArgsConstructor
public class RegistrationController {

    /** Kimlik numarası ile e-postadan hangisinin kayıtlı olduğunu açıklamaz. */
    private static final String REJECTED_MESSAGE = "Bu bilgilerle çevrimiçi kayıt yapılamadı. Hastanemizde "
            + "kaydınız varsa danışmadan etkinleştirme kodu alıp hesabınızı etkinleştirebilirsiniz.";

    private final PatientRegistrationService registrationService;

    @GetMapping
    public String showForm(@AuthenticationPrincipal AuthenticatedUser currentUser, Model model) {
        if (currentUser != null) {
            return "redirect:/";
        }
        model.addAttribute("form", new PatientRegistrationForm());
        return "auth/register";
    }

    @PostMapping
    public String register(@AuthenticationPrincipal AuthenticatedUser currentUser,
                           @Valid @ModelAttribute("form") PatientRegistrationForm form, BindingResult binding) {
        if (currentUser != null) {
            return "redirect:/";
        }
        if (!Objects.equals(form.getPassword(), form.getPasswordRepeat())) {
            binding.rejectValue("passwordRepeat", "mismatch", "Parolalar aynı değil.");
        }
        return !binding.hasErrors() && save(form, binding) ? "redirect:/login?registered" : "auth/register";
    }

    private boolean save(PatientRegistrationForm form, BindingResult binding) {
        try {
            registrationService.register(form);
            return true;
        } catch (DuplicateAccountException exception) {
            if (DuplicateAccountException.USERNAME.equals(exception.getField())) {
                binding.rejectValue("username", "conflict", "Bu kullanıcı adı alınmış.");
            } else {
                binding.reject("rejected", REJECTED_MESSAGE);
            }
        } catch (RegistrationRejectedException | DataIntegrityViolationException
                 | UncategorizedDataAccessException exception) {
            // Aynı anda gelen iki kayıttan ikincisini veritabanı reddeder; ileti ayrıntı vermez.
            binding.reject("rejected", REJECTED_MESSAGE);
        }
        return false;
    }
}
