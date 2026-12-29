package com.polat.smarthospital.dto;

import com.polat.smarthospital.enums.RoleName;

/** Roller ekranındaki satır: rol, yetkileri ve kullanıcı sayısı. */
public record RoleView(RoleName role, String permissions, long userCount) {
}
