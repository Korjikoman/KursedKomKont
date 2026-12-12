package com.example.kursed.admin.dto;

import com.example.kursed.accountant.dto.UserData;
import com.example.kursed.security.AssignedRole;
import com.example.kursed.security.Permission;
import com.example.kursed.security.Role;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Поля для изменения роли и прав юзера")
public record Change(
    @Schema(description = "Информация о юзере, чтобы его можно бвло найти")
    UserData userData,

    @Schema(description = "Новая роль, если её нужно изменить")
    Role role,

    @Schema(description = "Новый уровень прав, если его нужно изменить")
    Permission permission,

    @Schema(description = "Полный список ролей с правами. Для нескольких ролей передайте этот список")
    List<AssignedRole> roles
) {}
