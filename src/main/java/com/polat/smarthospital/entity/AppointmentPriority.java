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

/** Randevu öncelik tanımı. */
@Entity
@Table(name = "randevu_oncelikleri")
@Getter
@Setter
@NoArgsConstructor
public class AppointmentPriority {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "priority_id")
    private Long priorityId;

    @Column(name = "priority_name", nullable = false, unique = true, length = 30)
    private String priorityName;

    /** Öncelik düzeyi; veritabanı 1-5 aralığını zorunlu tutar. */
    @Column(name = "priority_level", nullable = false, unique = true)
    private Short priorityLevel;

    @Column(name = "description", columnDefinition = "text")
    private String description;
}
