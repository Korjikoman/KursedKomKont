package com.example.kursed.accountant.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Данные для поиска учётной записи")
public class UserData {
    @Schema(description = "UUID учётной записи")
    private UUID userId;
    @Schema(description = "Логин учётной записи")
    private String login;
    @Schema(description = "Имя в привязанной анкете")
    private String name;
    @Schema(description = "Фамилия в привязанной анкете")
    private String surname;
    @Schema(description = "Отчество в привязанной анкете")
    private String patronymic;
}
