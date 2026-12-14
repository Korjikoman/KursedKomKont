package com.example.kursed.admissions.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Направление и его место в списке предпочтений абитуриента")
public record AdmissionPriority(
    @Schema(description = "Приоритет, где 1 — первое предпочтение")
    int priority,
    @Schema(description = "Выбранное направление")
    AdmissionProgram program
) {}
