package com.example.kursed.accountant.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.UUID;

@Schema(description = "Строка отчёта об успеваемости и платежах студента")
public record StudentRow(
    @Schema(description = "UUID студента")
    UUID studentId,
    @Schema(description = "Имя студента")
    String studentName,
    @Schema(description = "Фамилия студента")
    String studentSurname,
    @Schema(description = "Отчество студента")
    String studentPatronymic,
    @Schema(description = "Средний балл по вступительным экзаменам")
    BigDecimal rating,
    @Schema(description = "Код направления подготовки студента")
    String directionCode,
    @Schema(description = "Название учебной группы")
    String group,
    @Schema(description = "Сумма баллов по вступительным экзаменам")
    long totalScore,
    @Schema(description = "Сумма платежей за текущий календарный год в рублях")
    BigDecimal paidThisYear
) {}
