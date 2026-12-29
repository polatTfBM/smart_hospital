package com.polat.smarthospital.enums;

/** Hastanın giriş hesabının ve etkinleştirme kodunun durumu. */
public enum PatientAccountStatus {

    /** Hastanın giriş hesabı var; kod üretilemez. */
    LINKED,
    /** Hesap da kullanılabilir kod da yok. */
    NO_CODE,
    CODE_ACTIVE,
    CODE_EXPIRED,
    /** Yanlış deneme hakkı bitti. */
    CODE_BLOCKED
}
