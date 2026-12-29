package com.polat.smarthospital.dto;

import com.polat.smarthospital.enums.RoleName;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;

/** Hesap güncelleme formu. */
@Getter
@Setter
public class UserForm {

    @NotBlank(message = "E-posta zorunludur.")
    @Email(message = "Geçerli bir e-posta adresi girin.")
    @Size(max = 120, message = "E-posta en fazla 120 karakter olabilir.")
    private String email;

    @NotNull(message = "Rol seçin.")
    private RoleName role;

    /** Yalnızca hasta rolünde kullanılır; hesabı hasta kaydına bağlar. */
    @Pattern(regexp = "|[0-9]{11}", message = "T.C. kimlik no 11 rakam olmalıdır.")
    private String nationalId;
}
