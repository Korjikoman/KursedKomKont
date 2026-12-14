package com.example.kursed.admin.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Новый логин, пароль или оба значения для сотрудника")
public record EmployeeCredentialsUpdate(
    @Schema(description = "Новый логин для входа")
    String login,
    @Schema(description = "Новый пароль для входа", accessMode = Schema.AccessMode.WRITE_ONLY)
    String password
) {}
