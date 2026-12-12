package com.example.kursed.security.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Новый токен доступа")
public record AccessToken(
    @Schema(description = "JWT доступа на один час для заголовка Authorization: Bearer")
    String accessToken
) {}
