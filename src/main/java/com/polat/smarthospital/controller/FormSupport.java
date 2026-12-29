package com.polat.smarthospital.controller;

import com.polat.smarthospital.exception.DatabaseRuleMessage;
import com.polat.smarthospital.exception.DuplicateAccountException;
import com.polat.smarthospital.exception.FieldConflictException;
import com.polat.smarthospital.exception.RecordInUseException;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.UncategorizedDataAccessException;
import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Form ve silme işlemlerinde hataları ekrana taşıyan ortak yardımcı. */
final class FormSupport {

    private static final String GENERIC_MESSAGE = "Kayıt veritabanı kurallarına uymadığı için kaydedilemedi. "
            + "Bilgileri kontrol edip yeniden deneyin.";

    private FormSupport() {
    }

    /**
     * Form hatasızsa kaydetmeyi dener, iş kuralı hatalarını ilgili alana bağlar.
     *
     * @return kayıt başarılıysa true
     */
    static boolean save(BindingResult binding, Runnable action) {
        if (binding.hasErrors()) {
            return false;
        }
        try {
            action.run();
            return true;
        } catch (FieldConflictException exception) {
            binding.rejectValue(exception.getField(), "conflict", exception.getMessage());
        } catch (DuplicateAccountException exception) {
            String message = "email".equals(exception.getField())
                    ? "Bu e-posta adresi başka bir hesapta kullanılıyor."
                    : "Bu kullanıcı adı alınmış.";
            binding.rejectValue(exception.getField(), "conflict", message);
        } catch (DataIntegrityViolationException | UncategorizedDataAccessException exception) {
            // Kısıt ihlali ya da prosedür ve trigger'ların reddettiği kayıt.
            binding.reject("integrity", DatabaseRuleMessage.find(exception).orElse(GENERIC_MESSAGE));
        }
        return false;
    }

    /** Silmeyi dener ve sonucu bildirim olarak listeye taşır. */
    static void delete(RedirectAttributes redirect, String successMessage, Runnable action) {
        try {
            action.run();
            redirect.addFlashAttribute("successMessage", successMessage);
        } catch (RecordInUseException exception) {
            redirect.addFlashAttribute("errorMessage", exception.getMessage());
        }
    }

    /** Formu olmayan bir işlemi dener ve sonucu bildirim olarak taşır. */
    static void run(RedirectAttributes redirect, String successMessage, Runnable action) {
        try {
            action.run();
            redirect.addFlashAttribute("successMessage", successMessage);
        } catch (RecordInUseException | FieldConflictException exception) {
            redirect.addFlashAttribute("errorMessage", exception.getMessage());
        } catch (DataIntegrityViolationException | UncategorizedDataAccessException exception) {
            redirect.addFlashAttribute("errorMessage",
                    DatabaseRuleMessage.find(exception).orElse(GENERIC_MESSAGE));
        }
    }

    /** Alanı ekranda ayrı gösterilmeyen küçük formlarda ilk doğrulama hatasını bildirime çevirir. */
    static void run(RedirectAttributes redirect, BindingResult binding, String successMessage, Runnable action) {
        if (binding.hasErrors()) {
            redirect.addFlashAttribute("errorMessage", binding.getAllErrors().getFirst().getDefaultMessage());
            return;
        }
        run(redirect, successMessage, action);
    }
}
