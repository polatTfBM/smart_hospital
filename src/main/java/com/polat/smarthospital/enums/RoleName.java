package com.polat.smarthospital.enums;

import java.util.Arrays;
import java.util.Optional;

/**
 * Uygulamanın tanıdığı kullanıcı rolleri; adlar roles.role_name değerleriyle aynıdır.
 * Sıralama önemlidir: birden fazla rolü olan kullanıcı ilk sıradaki rolün paneline gider.
 */
public enum RoleName {

    ADMIN("Yönetici", "/admin"),
    DOCTOR("Doktor", "/doctor"),
    RECEPTIONIST("Resepsiyonist", "/receptionist"),
    PATIENT("Hasta", "/patient");

    private static final String AUTHORITY_PREFIX = "ROLE_";

    private final String displayName;
    private final String homePath;

    RoleName(String displayName, String homePath) {
        this.displayName = displayName;
        this.homePath = homePath;
    }

    /** Arayüzde gösterilen Türkçe ad. */
    public String getDisplayName() {
        return displayName;
    }

    /** Rolün panel adresi. */
    public String getHomePath() {
        return homePath;
    }

    /** Spring Security yetki adı. */
    public String getAuthority() {
        return AUTHORITY_PREFIX + name();
    }

    /** Veritabanındaki rol adını eşler; tanınmayan rol yetki vermez. */
    public static Optional<RoleName> fromDatabase(String roleName) {
        return Arrays.stream(values()).filter(role -> role.name().equals(roleName)).findFirst();
    }
}
