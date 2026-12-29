package com.polat.smarthospital.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Muayene kaydı. */
@Entity
@Table(name = "muayene_kayitlari")
@Getter
@Setter
@NoArgsConstructor
public class MedicalRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "record_id")
    private Long recordId;

    /** Silme kuralı: RESTRICT. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    /** Silme kuralı: RESTRICT. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "doctor_id", nullable = false)
    private Doctor doctor;

    /** Silme kuralı: SET NULL. */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "appointment_id", unique = true)
    private Appointment appointment;

    @Column(name = "examination_date", nullable = false)
    private LocalDateTime examinationDate;

    @Column(name = "symptoms", columnDefinition = "text")
    private String symptoms;

    @Column(name = "examination_notes", columnDefinition = "text")
    private String examinationNotes;

    @Column(name = "follow_up_required", nullable = false)
    private boolean followUpRequired;

    /** Muayenede konulan tanılar. */
    @OneToMany(mappedBy = "medicalRecord")
    private List<MedicalRecordDiagnosis> recordDiagnoses = new ArrayList<>();

    /** Muayeneye bağlı tetkik sonuçları. */
    @OneToMany(mappedBy = "medicalRecord")
    private List<ExaminationResult> examinationResults = new ArrayList<>();

    /** Tarih verilmemişse veritabanındaki varsayılan gibi şimdiki zamanı atar. */
    @PrePersist
    void setDefaultDate() {
        if (examinationDate == null) {
            examinationDate = LocalDateTime.now();
        }
    }
}
