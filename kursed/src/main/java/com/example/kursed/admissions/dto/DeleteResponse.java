package com.example.kursed.admissions.dto;

import io.swagger.v3.oas.annotations.media.Schema;


public record DeleteResponse(
    @Schema(description = "HTTP-статус операции")
    int responseCode

) {
}
