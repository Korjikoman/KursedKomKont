package com.example.kursed.admissions.dto;

import com.example.kursed.security.Role;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Schema(description = "Учётные данные, которые комиссия получает после регистрации абитуриента")
public record RegisteredApplicantAccount(
    @Schema(description = "UUID зарегистрированной анкеты")
    UUID applicantId,
    @Schema(description = "Логин абитуриента")
    String login,
    @Schema(description = "Пароль абитуриента")
    String password,
    @Schema(description = "Роль новой учётной записи")
    Role role
) {}
