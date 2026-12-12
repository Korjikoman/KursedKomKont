package com.example.kursed.security.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Данные для входа в учётную запись")
public record LoginRequest(
    @Schema(description = "Логин учётной записи")
    String login,
    @Schema(description = "Пароль учётной записи", accessMode = Schema.AccessMode.WRITE_ONLY)
    String password
) {}
