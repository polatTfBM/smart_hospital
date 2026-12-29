package com.polat.smarthospital.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import org.hibernate.annotations.Generated;

/** Kendiliğinden yönlendirilemeyen ve danışmanın değerlendireceği şikâyet. */
@Entity
@Table(name = "sikayet_basvurulari")
@Getter
@Setter
@NoArgsConstructor
public class TriageRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "request_id")
    private Long requestId;

    /** Silme kuralı: CASCADE. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    /** Kuralların önerdiği bölüm; bulunamadıysa boştur. Silme kuralı: SET NULL. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "suggested_department_id")
    private Department suggestedDepartment;

    /** Danışmanın açtığı randevu. Silme kuralı: SET NULL. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "appointment_id")
    private Appointment appointment;

    /** Başvuruyu sonuçlandıran hesap. Silme kuralı: SET NULL. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resolved_by")
    private User resolvedBy;

    @Column(name = "complaint", nullable = false, columnDefinition = "text")
    private String complaint;

    /** İzin verilen değerler: Hafif, Orta, Şiddetli. */
    @Column(name = "severity", nullable = false, length = 10)
    private String severity;

    @Column(name = "duration_days", nullable = false)
    private Integer durationDays;

    /** İzin verilen değerler TriageUrgency içindedir. */
    @Column(name = "urgency", nullable = false, length = 10)
    private String urgency;

    /** Kuralların gerekçesi; danışma görevlisine gösterilir. */
    @Column(name = "evaluation", nullable = false, columnDefinition = "text")
    private String evaluation;

    /** İzin verilen değerler TriageStatus içindedir. */
    @Column(name = "status", nullable = false, length = 15)
    private String status;

    @Column(name = "resolution_note", columnDefinition = "text")
    private String resolutionNote;

    /** Kayıt zamanı; değeri veritabanı (CURRENT_TIMESTAMP) üretir. */
    @Generated
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;
}
