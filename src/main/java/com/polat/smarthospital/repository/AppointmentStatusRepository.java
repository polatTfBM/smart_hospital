package com.polat.smarthospital.repository;

import java.util.List;

import com.polat.smarthospital.entity.AppointmentStatus;

import org.springframework.data.jpa.repository.JpaRepository;

/** randevu_durumlari tablosuna veri erişimi. */
public interface AppointmentStatusRepository extends JpaRepository<AppointmentStatus, Long> {

    List<AppointmentStatus> findAllByOrderByStatusIdAsc();
}
