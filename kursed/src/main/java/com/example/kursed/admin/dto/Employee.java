package com.example.kursed.admin.dto;

import com.example.kursed.security.AssignedRole;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.UUID;

@Schema(description = "Карточка сотрудника с логином, действующей ролью и правами")
public record Employee(
    @Schema(description = "UUID сотрудника для обращения к его карточке и правам")
    UUID employeeId,
    @Schema(description = "Имя пользователя для входа")
    String login,
    @Schema(description = "Назначенные роли сотрудника с отдельными правами для каждой роли",
        requiredMode = Schema.RequiredMode.REQUIRED)
    List<AssignedRole> roles
) {}
