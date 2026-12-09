package com.example.kursed.admin.dto;

import com.example.kursed.security.Role;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Schema(description = "Подтверждение создания учётной записи портала для указанного профиля")
public record PortalAccount(
    @Schema(description = "UUID созданной учётной записи")
    UUID accountId,
    @Schema(description = "UUID анкеты абитуриента или профиля студента")
    UUID applicantId,
    @Schema(description = "Имя пользователя для входа")
    String login,
    @Schema(description = "Роль созданной учётной записи портала")
    Role role
) {}
