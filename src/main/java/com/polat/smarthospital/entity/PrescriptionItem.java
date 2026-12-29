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
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.List;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Reçetedeki ilaç kalemi. */
@Entity
@Table(name = "recete_kalemleri")
@Getter
@Setter
@NoArgsConstructor
public class PrescriptionItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "prescription_item_id")
    private Long prescriptionItemId;

    /** Silme kuralı: CASCADE. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "prescription_id", nullable = false)
    private Prescription prescription;

    /** Silme kuralı: RESTRICT. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "medication_id", nullable = false)
    private Medication medication;

    @Column(name = "dosage", nullable = false, length = 50)
    private String dosage;

    @Column(name = "frequency", nullable = false, length = 50)
    private String frequency;

    /** Kullanım süresi (gün); veritabanı 0'dan büyük olmasını zorunlu tutar. */
    @Column(name = "duration_days", nullable = false)
    private Short durationDays;

    @Column(name = "instructions", columnDefinition = "text")
    private String instructions;

    /** İlaç kullanım kayıtları. */
    @OneToMany(mappedBy = "prescriptionItem")
    private List<MedicationAdministrationLog> administrationLogs = new ArrayList<>();
}
