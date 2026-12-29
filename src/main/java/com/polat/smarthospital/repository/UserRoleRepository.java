package com.polat.smarthospital.repository;

import com.polat.smarthospital.entity.UserRole;
import com.polat.smarthospital.entity.UserRoleId;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** kullanici_rolleri tablosuna veri erişimi. */
public interface UserRoleRepository extends JpaRepository<UserRole, UserRoleId> {

    boolean existsByRoleRoleName(String roleName);

    /** Verilen hesapların rollerini tek sorguda getirir. */
    @Query("select ur from UserRole ur join fetch ur.role where ur.id.userId in :userIds")
    List<UserRole> findWithRoleByUserIds(@Param("userIds") Collection<Long> userIds);

    long countByRole_RoleName(String roleName);
}
