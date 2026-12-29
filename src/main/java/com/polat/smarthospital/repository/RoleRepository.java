package com.polat.smarthospital.repository;

import com.polat.smarthospital.entity.Role;

import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** roller tablosuna veri erişimi. */
public interface RoleRepository extends JpaRepository<Role, Long> {

    Optional<Role> findByRoleName(String roleName);

    /** Rol satırını kilitler; aynı role ait hesap değişikliklerini sıraya alır. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Role r where r.roleName = :roleName")
    Optional<Role> findAndLockByRoleName(@Param("roleName") String roleName);
}
