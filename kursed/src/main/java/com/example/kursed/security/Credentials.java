package com.example.kursed.security;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.UUID;

@Schema(description = "Учётная запись и все назначенные роли для проверки входа")
public record Credentials(
    @Schema(description = "UUID учётной записи для проверки владельца данных")
    UUID accountId,
    @Schema(description = "Имя пользователя для входа")
    String login,
    @Schema(description = "Хеш пароля для проверки входа")
    String passwordHash,
    @Schema(description = "UUID анкеты, если аккаунт привязан к абитуриенту")
    UUID applicantId,
    @Schema(description = "Все роли аккаунта с отдельными правами для каждой роли")
    List<AssignedRole> roles
) {}
