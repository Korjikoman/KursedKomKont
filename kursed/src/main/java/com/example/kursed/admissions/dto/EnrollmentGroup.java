package com.example.kursed.admissions.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Schema(description = "Учебная группа, доступная для зачисления на программу из заявления")
public record EnrollmentGroup(
    @Schema(description = "UUID учебной группы")
    UUID groupId,
    @Schema(description = "UUID образовательной программы, для которой доступна группа")
    UUID programId,
    @Schema(description = "Название учебной группы")
    String groupName
) {}
