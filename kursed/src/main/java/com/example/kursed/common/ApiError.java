package com.example.kursed.common;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Единый ответ API при ошибке обработки запроса")
public record ApiError(
    @Schema(description = "HTTP-статус операции")
    int responseCode,
    @Schema(description = "Признак ошибки при обработке запроса")
    boolean isError,
    @Schema(description = "Текст ошибки, если она возникла")
    String error
) {
    public ApiError(int responseCode, String error) {
        this(responseCode, true, error);
    }
}
