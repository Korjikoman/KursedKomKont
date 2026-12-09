package com.example.kursed.accountant.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(description = "Строка бухгалтерского отчёта о просроченной задолженности")
public record Debtor(
    @Schema(description = "Имя студента")
    String studentName,
    @Schema(description = "Фамилия студента")
    String studentSurname,
    @Schema(description = "Отчество студента")
    String studentPatronymic,
    @Schema(description = "Сумма просроченной задолженности в рублях")
    BigDecimal debt,
    @Schema(description = "Код направления подготовки студента")
    String directionCode,
    @Schema(description = "Название учебной группы")
    String group
) {}
