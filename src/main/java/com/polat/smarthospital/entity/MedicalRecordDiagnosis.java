package com.polat.smarthospital.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Muayene ile tanı arasındaki çoka-çok ilişki satırı. */
@Entity
@Table(name = "muayene_tanilari")
@Getter
@Setter
@NoArgsConstructor
public class MedicalRecordDiagnosis {

    @EmbeddedId
    private MedicalRecordDiagnosisId id = new MedicalRecordDiagnosisId();

    /** Silme kuralı: CASCADE. */
    @MapsId("recordId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "record_id", nullable = false)
    private MedicalRecord medicalRecord;

    /** Silme kuralı: RESTRICT. */
    @MapsId("diagnosisId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "diagnosis_id", nullable = false)
    private Diagnosis diagnosis;

    @Column(name = "notes", columnDefinition = "text")
    private String notes;
}
