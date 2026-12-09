package com.example.kursed.admin.dto;

import com.example.kursed.security.Role;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Schema(description = "Данные для выдачи доступа к порталу абитуриенту или зачисленному студенту")
public record PortalCreate(
    @Schema(description = "UUID анкеты абитуриента или профиля студента")
    UUID applicantId,
    @Schema(description = "Имя пользователя для входа")
    String login,
    @Schema(description = "Начальный пароль для входа в портал", accessMode = Schema.AccessMode.WRITE_ONLY)
    String password,
    @Schema(description = "Роль портала для абитуриента или студента")
    Role role
) {}
