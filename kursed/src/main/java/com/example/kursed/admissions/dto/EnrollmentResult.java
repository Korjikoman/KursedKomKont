package com.example.kursed.admissions.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Schema(description = "Подтверждение зачисления и выданный номер студенческого билета")
public record EnrollmentResult(
    @Schema(description = "UUID студенческой записи")
    UUID studentId,
    @Schema(description = "Уникальный номер студенческого билета из восьми цифр")
    String recordBookNumber,
    @Schema(description = "Название учебной группы, в которую зачислен студент")
    String group
) {}
