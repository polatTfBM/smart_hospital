package com.polat.smarthospital.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import org.hibernate.annotations.Generated;

/** Sisteme giriş yapan kullanıcı hesabı. */
@Entity
@Table(name = "kullanicilar")
@Getter
@Setter
@NoArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "username", nullable = false, unique = true, length = 50)
    private String username;

    /** Parolanın özeti; açık metin parola asla yazılmaz. */
    @Column(name = "password_hash", nullable = false, columnDefinition = "text")
    private String passwordHash;

    @Column(name = "email", nullable = false, unique = true, length = 120)
    private String email;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    /** Kayıt zamanı; değeri veritabanı (CURRENT_TIMESTAMP) üretir. */
    @Generated
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private LocalDateTime createdAt;

    /** Kullanıcıya atanmış roller. */
    @OneToMany(mappedBy = "user")
    private List<UserRole> userRoles = new ArrayList<>();
}
