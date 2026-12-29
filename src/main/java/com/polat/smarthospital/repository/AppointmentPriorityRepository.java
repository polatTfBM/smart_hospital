package com.polat.smarthospital.repository;

import java.util.List;

import com.polat.smarthospital.entity.AppointmentPriority;

import org.springframework.data.jpa.repository.JpaRepository;

/** randevu_oncelikleri tablosuna veri erişimi. */
public interface AppointmentPriorityRepository extends JpaRepository<AppointmentPriority, Long> {

    List<AppointmentPriority> findAllByOrderByPriorityLevelAsc();
}
