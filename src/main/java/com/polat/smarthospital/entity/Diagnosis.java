package com.polat.smarthospital.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Tanı kataloğu kaydı. */
@Entity
@Table(name = "tanilar")
@Getter
@Setter
@NoArgsConstructor
public class Diagnosis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "diagnosis_id")
    private Long diagnosisId;

    @Column(name = "diagnosis_code", nullable = false, unique = true, length = 30)
    private String diagnosisCode;

    @Column(name = "diagnosis_name", nullable = false, length = 150)
    private String diagnosisName;

    @Column(name = "description", columnDefinition = "text")
    private String description;
}
