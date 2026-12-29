package com.polat.smarthospital.dto;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import com.polat.smarthospital.entity.User;
import com.polat.smarthospital.entity.UserRole;
import com.polat.smarthospital.enums.RoleName;

/** Listede gösterilen hesap bilgisi; parola özeti bilerek taşınmaz. */
public record UserView(Long id, String username, String email, List<RoleName> roles, boolean active,
                       LocalDateTime createdAt) {

    public static UserView from(User user, Collection<UserRole> userRoles) {
        List<RoleName> roles = userRoles.stream()
                .map(userRole -> RoleName.fromDatabase(userRole.getRole().getRoleName()))
                .flatMap(Optional::stream)
                .sorted()
                .toList();
        return new UserView(user.getUserId(), user.getUsername(), user.getEmail(), roles, user.isActive(),
                user.getCreatedAt());
    }

    /** Rollerin virgülle ayrılmış Türkçe adları. */
    public String roleNames() {
        return roles.isEmpty() ? "Rol yok"
                : roles.stream().map(RoleName::getDisplayName).collect(Collectors.joining(", "));
    }
}
