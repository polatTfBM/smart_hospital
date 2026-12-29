package com.polat.smarthospital.controller;

import java.util.List;
import java.util.Objects;

import com.polat.smarthospital.dto.PasswordForm;
import com.polat.smarthospital.dto.UserCreateForm;
import com.polat.smarthospital.dto.UserForm;
import com.polat.smarthospital.dto.UserListQuery;
import com.polat.smarthospital.enums.RoleName;
import com.polat.smarthospital.exception.AccountRuleException;
import com.polat.smarthospital.security.AuthenticatedUser;
import com.polat.smarthospital.service.UserManagementService;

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
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Yöneticinin kullanıcı hesabı ekranları. */
@Controller
@RequestMapping("/admin/users")
@RequiredArgsConstructor
public class UserController {

    private final UserManagementService userService;

    /** Koruma kurallarında ve ekranda yöneticinin kendi hesabını ayırmak için kullanılır. */
    @ModelAttribute("currentUserId")
    Long currentUserId(@AuthenticationPrincipal AuthenticatedUser currentUser) {
        return currentUser.getUserId();
    }

    @ModelAttribute("assignableRoles")
    List<RoleName> assignableRoles() {
        return UserManagementService.ASSIGNABLE_ROLES;
    }

    @GetMapping
    public String list(UserListQuery query, Model model) {
        model.addAttribute("query", query);
        model.addAttribute("page", userService.search(query));
        model.addAttribute("roles", RoleName.values());
        return "admin/users/list";
    }

    @GetMapping("/new")
    public String createForm(Model model) {
        model.addAttribute("form", new UserCreateForm());
        return "admin/users/form";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("form") UserCreateForm form, BindingResult binding,
                         RedirectAttributes redirect) {
        requireSamePassword(form.getPassword(), form.getPasswordRepeat(), binding);
        if (!FormSupport.save(binding, () -> userService.create(form))) {
            return "admin/users/form";
        }
        redirect.addFlashAttribute("successMessage", "Kullanıcı hesabı açıldı.");
        return "redirect:/admin/users";
    }

    @GetMapping("/{id:[0-9]+}")
    public String detail(@PathVariable Long id, Model model) {
        model.addAttribute("passwordForm", new PasswordForm());
        return showDetail(id, model);
    }

    @GetMapping("/{id:[0-9]+}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("form", userService.getForm(id));
        return showEditForm(id, model);
    }

    @PostMapping("/{id:[0-9]+}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("form") UserForm form, BindingResult binding,
                         @ModelAttribute("currentUserId") Long currentUserId, Model model,
                         RedirectAttributes redirect) {
        if (!FormSupport.save(binding, () -> userService.update(id, form, currentUserId))) {
            return showEditForm(id, model);
        }
        redirect.addFlashAttribute("successMessage", "Kullanıcı hesabı güncellendi.");
        return "redirect:/admin/users";
    }

    @PostMapping("/{id:[0-9]+}/activate")
    public String activate(@PathVariable Long id, RedirectAttributes redirect) {
        userService.activate(id);
        redirect.addFlashAttribute("successMessage", "Hesap etkinleştirildi.");
        return "redirect:/admin/users/" + id;
    }

    @PostMapping("/{id:[0-9]+}/deactivate")
    public String deactivate(@PathVariable Long id, @ModelAttribute("currentUserId") Long currentUserId,
                             RedirectAttributes redirect) {
        run(redirect, "Hesap pasifleştirildi, açık oturumları kapatıldı.",
                () -> userService.deactivate(id, currentUserId));
        return "redirect:/admin/users/" + id;
    }

    @PostMapping("/{id:[0-9]+}/password")
    public String changePassword(@PathVariable Long id, @Valid @ModelAttribute("passwordForm") PasswordForm form,
                                 BindingResult binding, Model model, RedirectAttributes redirect) {
        requireSamePassword(form.getPassword(), form.getPasswordRepeat(), binding);
        if (!FormSupport.save(binding, () -> userService.changePassword(id, form.getPassword()))) {
            return showDetail(id, model);
        }
        redirect.addFlashAttribute("successMessage", "Yeni parola kaydedildi, açık oturumlar kapatıldı.");
        return "redirect:/admin/users/" + id;
    }

    @PostMapping("/{id:[0-9]+}/delete")
    public String delete(@PathVariable Long id, @ModelAttribute("currentUserId") Long currentUserId,
                         RedirectAttributes redirect) {
        run(redirect, "Kullanıcı hesabı silindi.", () -> userService.delete(id, currentUserId));
        return "redirect:/admin/users";
    }

    private String showDetail(Long id, Model model) {
        model.addAttribute("user", userService.getDetail(id));
        return "admin/users/detail";
    }

    private String showEditForm(Long id, Model model) {
        model.addAttribute("id", id);
        model.addAttribute("user", userService.getDetail(id));
        return "admin/users/form";
    }

    private static void requireSamePassword(String password, String repeat, BindingResult binding) {
        if (!Objects.equals(password, repeat)) {
            binding.rejectValue("passwordRepeat", "mismatch", "Parolalar aynı değil.");
        }
    }

    private static void run(RedirectAttributes redirect, String successMessage, Runnable action) {
        try {
            action.run();
            redirect.addFlashAttribute("successMessage", successMessage);
        } catch (AccountRuleException exception) {
            redirect.addFlashAttribute("errorMessage", exception.getMessage());
        }
    }
}
