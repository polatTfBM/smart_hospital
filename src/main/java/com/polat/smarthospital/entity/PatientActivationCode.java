package com.polat.smarthospital.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Kayıtlı hastanın giriş hesabını açabilmesi için verilen tek kullanımlık kod; hasta başına tek satır. */
@Entity
@Table(name = "hasta_etkinlestirme_kodlari")
@Getter
@Setter
@NoArgsConstructor
public class PatientActivationCode {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "code_id")
    private Long codeId;

    /** Silme kuralı: CASCADE. */
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false, unique = true)
    private Patient patient;

    /** Kodun BCrypt özeti; düz hali hiçbir yerde saklanmaz. */
    @Column(name = "code_hash", nullable = false, columnDefinition = "text")
    private String codeHash;

    /** Kodu üreten görevli. Silme kuralı: SET NULL. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;

    /** Kod yenilenince güncellendiği için değeri uygulama yazar. */
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @Column(name = "used_at")
    private LocalDateTime usedAt;

    /** Yanlış deneme sayısı; veritabanı 0 ile 5 arasında olmasını zorunlu tutar. */
    @Column(name = "failed_attempts", nullable = false)
    private int failedAttempts;
}
