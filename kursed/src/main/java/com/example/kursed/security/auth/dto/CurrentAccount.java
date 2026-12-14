package com.example.kursed.security.auth.dto;

import com.example.kursed.security.AssignedRole;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.UUID;

@Schema(description = "Текущая авторизованная учётная запись")
public record CurrentAccount(
    @Schema(description = "UUID учётной записи из подтверждённого JWT")
    UUID accountId,
    @Schema(description = "Логин текущей учётной записи")
    String login,
    @Schema(description = "Назначенные роли и права текущей учётной записи")
    List<AssignedRole> roles
) {}
