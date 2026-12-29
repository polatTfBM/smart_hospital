package com.polat.smarthospital.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** İlaç kullanım kaydı. */
@Entity
@Table(name = "ilac_kullanim_kayitlari")
@Getter
@Setter
@NoArgsConstructor
public class MedicationAdministrationLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "log_id")
    private Long logId;

    /** Silme kuralı: CASCADE. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "prescription_item_id", nullable = false)
    private PrescriptionItem prescriptionItem;

    @Column(name = "taken_at", nullable = false)
    private LocalDateTime takenAt;

    /** İzin verilen değerler: Alındı, Atlandı. */
    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @Column(name = "notes", columnDefinition = "text")
    private String notes;

    /** Tarih verilmemişse veritabanındaki varsayılan gibi şimdiki zamanı atar. */
    @PrePersist
    void setDefaultDate() {
        if (takenAt == null) {
            takenAt = LocalDateTime.now();
        }
    }
}
