package com.example.kursed.security.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Данные для обновления access-токена")
public record RefreshRequest(
    @Schema(description = "Действующий refresh-токен", accessMode = Schema.AccessMode.WRITE_ONLY)
    String refreshToken
) {}
