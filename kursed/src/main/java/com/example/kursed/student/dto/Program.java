package com.example.kursed.student.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Schema(description = "Сведения об образовательной программе для личного кабинета студента")
public record Program(
    @Schema(description = "UUID специальности")
    UUID specialtyId,
    @Schema(description = "Название образовательной программы")
    String programName,
    @Schema(description = "Нормативный срок обучения в годах")
    int studyDuration,
    @Schema(description = "Форма обучения по программе")
    String studyForm
) {}
