package com.polat.smarthospital.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** muayene_tanilari tablosunun bileşik birincil anahtarı. */
@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class MedicalRecordDiagnosisId implements Serializable {

    @Column(name = "record_id")
    private Long recordId;

    @Column(name = "diagnosis_id")
    private Long diagnosisId;
}
