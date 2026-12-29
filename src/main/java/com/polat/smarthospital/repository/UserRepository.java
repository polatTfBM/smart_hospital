package com.polat.smarthospital.repository;

import com.polat.smarthospital.entity.User;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** kullanicilar tablosuna veri erişimi. */
public interface UserRepository extends JpaRepository<User, Long> {

    /** Kullanıcıyı rolleriyle birlikte tek sorguda getirir. */
    @Query("""
            select distinct u from User u
            left join fetch u.userRoles userRole
            left join fetch userRole.role
            where u.username = :username
            """)
    Optional<User> findWithRolesByUsername(@Param("username") String username);

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndUserIdNot(String email, Long userId);

    /** Kullanıcı adı veya e-postaya göre arar; boş rol ve null durum bütün kayıtları getirir. */
    @Query("""
            select u from User u
            where lower(function('translate', concat(u.username, ' ', u.email),
                      'IİıĞğÜüŞşÖöÇç', 'iiigguussoocc')) like :pattern escape '\\'
              and (:active is null or u.active = :active)
              and (:roleName = '' or exists (
                      select ur from UserRole ur where ur.user = u and ur.role.roleName = :roleName))
            """)
    Page<User> search(@Param("pattern") String pattern, @Param("roleName") String roleName,
                      @Param("active") Boolean active, Pageable pageable);

    /** Verilen hesap dışında, bu role sahip etkin hesap sayısı. */
    @Query("""
            select count(ur) from UserRole ur
            where ur.role.roleName = :roleName and ur.user.active = true and ur.user.userId <> :userId
            """)
    long countOtherActiveUsers(@Param("roleName") String roleName, @Param("userId") Long userId);
}
