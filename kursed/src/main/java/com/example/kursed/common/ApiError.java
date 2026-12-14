package com.example.kursed.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Schema(description = "Единый ответ API при ошибке обработки запроса")
public record ApiError(
    @Schema(description = "HTTP-статус операции")
    int responseCode,
    @Schema(description = "Признак ошибки при обработке запроса")
    boolean isError,
    @Schema(description = "Текст ошибки, если она возникла")
    String error,
    @Schema(description = "UUID существующей анкеты, если конфликт документов однозначно указывает на неё")
    @JsonInclude(JsonInclude.Include.NON_NULL)
    UUID existingApplicantId
) {
    public ApiError(int responseCode, String error) {
        this(responseCode, true, error, null);
    }
}
