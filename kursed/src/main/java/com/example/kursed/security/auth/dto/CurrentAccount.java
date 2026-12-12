package com.example.kursed.security.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Schema(description = "Текущая авторизованная учётная запись")
public record CurrentAccount(
    @Schema(description = "UUID учётной записи из подтверждённого JWT")
    UUID accountId
) {}
