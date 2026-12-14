package com.example.kursed.admissions.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Параметры поиска анкеты. Заполненные поля применяются вместе")
public record ApplicantSearch(
    @Schema(description = "Имя или начало имени")
    String name,
    @Schema(description = "Фамилия или начало фамилии")
    String surname,
    @Schema(description = "Отчество или начало отчества")
    String patronymic,
    @Schema(description = "Точная серия паспорта")
    String passportSeries,
    @Schema(description = "Точный номер паспорта")
    String passportNumber,
    @Schema(description = "Точный СНИЛС, с разделителями или без них")
    String snilsNumber,
    @Schema(description = "Код направления из открытого заявления абитуриента")
    String directionCode
) {}
