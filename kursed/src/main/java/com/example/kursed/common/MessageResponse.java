package com.example.kursed.common;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Schema(description = "Подтверждение регистрации или сохранения документов абитуриента")
public record MessageResponse(
    @Schema(description = "HTTP-статус операции")
    int responseCode,
    @Schema(description = "Сообщение о результате сохранения")
    String response,
    @Schema(description = "UUID анкеты абитуриента или профиля студента")
    UUID applicantId
) {}
