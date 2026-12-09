package com.example.kursed.accountant.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Фильтр бухгалтерского отчёта по специальности")
public record SpecialtySelector(
    @Schema(description = "Код или UUID специальности для фильтрации отчёта")
    String specialityCode
) {}
