package com.polat.smarthospital.dto;

import com.polat.smarthospital.enums.RoleName;

/** Hesap detayı; hesabın bağlı olduğu doktor veya hasta kaydını da içerir. */
public record UserDetailView(UserView account, Long doctorId, String doctorName, Long patientId,
                             String patientName) {

    /** Bağlı kayıt nedeniyle rol değiştirilemiyorsa true döner. */
    public boolean roleLocked() {
        return doctorId != null && account.roles().contains(RoleName.DOCTOR)
                || patientId != null && account.roles().contains(RoleName.PATIENT);
    }
}
