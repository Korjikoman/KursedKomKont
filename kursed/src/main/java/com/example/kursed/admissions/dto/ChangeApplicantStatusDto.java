package com.example.kursed.admissions.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Schema(description = "Данные для зачисления на программу и в учебную группу")
public record ChangeApplicantStatusDto(
    @Schema(description = "UUID анкеты абитуриента")
    UUID applicantId,
    @Schema(description = "UUID образовательной программы из приоритетов")
    UUID programId,
    @Schema(description = "UUID учебной группы для выбранной программы", requiredMode = Schema.RequiredMode.REQUIRED)
    UUID groupId
) {
}
