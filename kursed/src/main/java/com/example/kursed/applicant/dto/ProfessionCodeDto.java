package com.example.kursed.applicant.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Параметры выбора направления или специальности для конкурсного рейтинга")
public record ProfessionCodeDto(
    @Schema(description = "Текстовый код направления подготовки")
    String professionCode,
    @Schema(description = "UUID специальности для определения кода направления")
    String specialtyId
) {}
