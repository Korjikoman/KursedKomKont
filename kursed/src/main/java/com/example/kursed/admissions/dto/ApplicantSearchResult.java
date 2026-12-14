package com.example.kursed.admissions.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Список анкет по условиям поиска")
public record ApplicantSearchResult(
    @Schema(description = "Первые найденные анкеты")
    List<ApplicantSearchRow> applicants,
    @Schema(description = "Есть дополнительные результаты, для которых следует уточнить поиск")
    boolean hasMore
) {}
