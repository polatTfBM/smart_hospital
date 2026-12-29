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

/** Tetkik kataloğu kaydı. */
@Entity
@Table(name = "tetkikler")
@Getter
@Setter
@NoArgsConstructor
public class Examination {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "examination_id")
    private Long examinationId;

    @Column(name = "examination_name", nullable = false, unique = true, length = 120)
    private String examinationName;

    @Column(name = "examination_type", nullable = false, length = 50)
    private String examinationType;

    @Column(name = "description", columnDefinition = "text")
    private String description;
}
