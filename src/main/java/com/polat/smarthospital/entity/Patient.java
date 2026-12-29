package com.polat.smarthospital.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.LocalDateTime;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import org.hibernate.annotations.DynamicUpdate;
import org.hibernate.annotations.Generated;

/**
 * Hasta kaydı.
 * Yalnızca değişen sütunlar yazılır; böylece form güncellemesi, aynı anda kurulan hesap bağlantısını silmez.
 */
@Entity
@DynamicUpdate
@Table(name = "hastalar")
@Getter
@Setter
@NoArgsConstructor
public class Patient {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "patient_id")
    private Long patientId;

    /** Kimlik numarası; veritabanı tam 11 rakam olmasını zorunlu tutar. */
    @Column(name = "national_id", nullable = false, unique = true, length = 11)
    private String nationalId;

    @Column(name = "first_name", nullable = false, length = 50)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 50)
    private String lastName;

    /** Doğum tarihi; veritabanı ileri tarihi kabul etmez. */
    @Column(name = "birth_date", nullable = false)
    private LocalDate birthDate;

    /** İzin verilen değerler: Erkek, Kadın, Diğer. */
    @Column(name = "gender", nullable = false, length = 15)
    private String gender;

    @Column(name = "phone", nullable = false, length = 20)
    private String phone;

    @Column(name = "email", unique = true, length = 120)
    private String email;

    @Column(name = "address", columnDefinition = "text")
    private String address;

    /** Kayıt zamanı; değeri veritabanı (CURRENT_TIMESTAMP) üretir. */
    @Generated
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private LocalDateTime createdAt;

    /** Hastanın giriş hesabı; hesabı yoksa boştur. Silme kuralı: SET NULL. */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", unique = true)
    private User user;
}
