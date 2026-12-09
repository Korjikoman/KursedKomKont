package com.example.kursed.applicant.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Ответ с конкурсным рейтингом абитуриентов по выбранному направлению")
public record ApplicantRatingDto(
    @Schema(description = "HTTP-статус операции")
    int responseCode,
    @Schema(description = "Упорядоченный список записей конкурсного рейтинга")
    List<ApplicantsRatingFromRepoDto> applicantsData,
    @Schema(description = "Признак ошибки при обработке запроса")
    boolean isError,
    @Schema(description = "Текст ошибки, если она возникла")
    String error
) {}
