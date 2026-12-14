package com.example.kursed.admissions.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Подтверждение регистрации или сохранения документов абитуриента")
public record RegisterResponseDto(
    @Schema(description = "HTTP-статус операции")
    int responseCode,
    @Schema(description = "Сообщение о результате сохранения")
    String response,
    @Schema(description = "UUID анкеты, логин и пароль абитуриента")
    RegisteredApplicantAccount createRequest
) {
}
