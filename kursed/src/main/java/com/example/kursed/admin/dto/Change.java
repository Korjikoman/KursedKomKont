package com.example.kursed.admin.dto;

import com.example.kursed.security.AssignedRole;
import com.example.kursed.security.Permission;
import com.example.kursed.security.Role;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Поля для изменения роли и прав сотрудника")
public record Change(
    @Schema(description = "Новая роль, если её нужно изменить")
    Role role,
    @Schema(description = "Новый уровень прав, если его нужно изменить")
    Permission permission,
    @Schema(description = "Полный список ролей с правами. Для нескольких ролей передайте этот список")
    List<AssignedRole> roles
) {}
