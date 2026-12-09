package com.example.kursed.admin.dto;

import com.example.kursed.security.AssignedRole;
import com.example.kursed.security.Permission;
import com.example.kursed.security.Role;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Данные для создания сотрудника и назначения начальных прав")
public record Create(
    @Schema(description = "Имя пользователя для входа")
    String login,
    @Schema(description = "Начальный пароль сотрудника", accessMode = Schema.AccessMode.WRITE_ONLY)
    String password,
    @Schema(description = "Начальная роль сотрудника", requiredMode = Schema.RequiredMode.AUTO)
    Role role,
    @Schema(description = "Право чтения или чтения и записи. По умолчанию разрешены чтение и запись")
    Permission permission,
    @Schema(description = "Полный список ролей с правами. Для нескольких ролей передайте этот список")
    List<AssignedRole> roles
) {}
