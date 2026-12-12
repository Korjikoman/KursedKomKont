package com.example.kursed.security.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Пара токенов, выданная после входа")
public record LoginTokens(
    @Schema(description = "JWT доступа на один час для заголовка Authorization: Bearer")
    String accessToken,
    @Schema(description = "Токен на 30 дней для получения нового access-токена")
    String refreshToken
) {}
