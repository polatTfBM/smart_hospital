package com.polat.smarthospital.controller;

import java.util.Objects;

import com.polat.smarthospital.dto.PatientActivationForm;
import com.polat.smarthospital.exception.DuplicateAccountException;
import com.polat.smarthospital.security.AuthenticatedUser;
import com.polat.smarthospital.service.PatientActivationService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/** Hastanede kaydı olan hastanın, danışmadan aldığı kodla hesabını açtığı ekran. */
@Controller
@RequestMapping("/activate")
@RequiredArgsConstructor
public class ActivationController {

    /** Bütün ret nedenlerinde aynıdır; kimlik numarasının kayıtlı olup olmadığını açıklamaz. */
    private static final String REJECTED_MESSAGE =
            "Kimlik numarası veya etkinleştirme kodu geçersiz. Yeni kod için danışmaya başvurun.";

    private final PatientActivationService activationService;

    @GetMapping
    public String showForm(@AuthenticationPrincipal AuthenticatedUser currentUser, Model model) {
        if (currentUser != null) {
            return "redirect:/";
        }
        model.addAttribute("form", new PatientActivationForm());
        return "auth/activate";
    }

    @PostMapping
    public String activate(@AuthenticationPrincipal AuthenticatedUser currentUser,
                           @Valid @ModelAttribute("form") PatientActivationForm form, BindingResult binding) {
        if (currentUser != null) {
            return "redirect:/";
        }
        if (!Objects.equals(form.getPassword(), form.getPasswordRepeat())) {
            binding.rejectValue("passwordRepeat", "mismatch", "Parolalar aynı değil.");
        }
        return !binding.hasErrors() && save(form, binding) ? "redirect:/login?activated" : "auth/activate";
    }

    private boolean save(PatientActivationForm form, BindingResult binding) {
        try {
            if (activationService.activate(form)) {
                return true;
            }
            binding.reject("rejected", REJECTED_MESSAGE);
        } catch (DuplicateAccountException exception) {
            binding.rejectValue(exception.getField(), "conflict",
                    DuplicateAccountException.USERNAME.equals(exception.getField())
                            ? "Bu kullanıcı adı alınmış." : "Bu e-posta adresi başka bir hesapta kullanılıyor.");
        } catch (DataIntegrityViolationException exception) {
            // Kullanıcı adı veya e-posta aynı anda başka bir hesapta kullanıldı; kod tüketilmedi.
            binding.reject("conflict", "Kullanıcı adı veya e-posta kullanılıyor. Değiştirip yeniden deneyin.");
        }
        return false;
    }
}
