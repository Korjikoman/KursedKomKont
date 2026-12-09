package com.example.kursed.accountant.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(description = "Реквизиты договора об оплате обучения для бухгалтерии")
public record Contract(
    @Schema(description = "Имя студента")
    String studentName,
    @Schema(description = "Фамилия студента")
    String studentSurname,
    @Schema(description = "Отчество студента")
    String studentPatronymic,
    @Schema(description = "Срок обучения по договору в календарных днях")
    int durationOfStudyDays,
    @Schema(description = "Полная стоимость обучения по договору в рублях")
    BigDecimal totalCost,
    @Schema(description = "Код направления подготовки по договору")
    String directionCode
) {}
