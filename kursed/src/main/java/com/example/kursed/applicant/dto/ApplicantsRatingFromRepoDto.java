package com.example.kursed.applicant.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Запись конкурсного рейтинга с баллами и приоритетом направления")
public record ApplicantsRatingFromRepoDto(
    @Schema(description = "Фамилия, имя и отчество абитуриента")
    String studentFullName,
    @Schema(description = "Номер страхового свидетельства СНИЛС")
    String snils,
    @Schema(description = "Приоритет, указанный абитуриентом для этого направления")
    Integer priority,
    @Schema(description = "Сумма лучших баллов по каждому виду экзамена за год приёмной кампании")
    Double totalScore
) {
}
