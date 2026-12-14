package com.example.kursed.admissions.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Schema(description = "Направление, доступное при подаче заявления")
public record AdmissionProgram(
    @Schema(description = "UUID образовательной программы")
    UUID programId,
    @Schema(description = "Код направления")
    String directionCode,
    @Schema(description = "Название программы")
    String programName,
    @Schema(description = "Форма обучения")
    String studyForm
) {}
