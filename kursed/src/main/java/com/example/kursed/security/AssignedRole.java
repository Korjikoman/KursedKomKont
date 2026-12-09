package com.example.kursed.security;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Назначенная аккаунту роль и права для этой роли")
public record AssignedRole(
    @Schema(description = "Роль для доступа к разделам системы", requiredMode = Schema.RequiredMode.REQUIRED)
    Role role,
    @Schema(description = "Право чтения или чтения и записи для указанной роли")
    Permission permission
) {}
