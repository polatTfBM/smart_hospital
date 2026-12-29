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

/** Tetkik sonucu. */
@Entity
@Table(name = "tetkik_sonuclari")
@Getter
@Setter
@NoArgsConstructor
public class ExaminationResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "result_id")
    private Long resultId;

    /** Silme kuralı: RESTRICT. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "examination_id", nullable = false)
    private Examination examination;

    /** Silme kuralı: CASCADE. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "record_id", nullable = false)
    private MedicalRecord medicalRecord;

    @Column(name = "result_value", nullable = false, columnDefinition = "text")
    private String resultValue;

    @Column(name = "result_date", nullable = false)
    private LocalDateTime resultDate;

    @Column(name = "notes", columnDefinition = "text")
    private String notes;

    /** Tarih verilmemişse veritabanındaki varsayılan gibi şimdiki zamanı atar. */
    @PrePersist
    void setDefaultDate() {
        if (resultDate == null) {
            resultDate = LocalDateTime.now();
        }
    }
}
