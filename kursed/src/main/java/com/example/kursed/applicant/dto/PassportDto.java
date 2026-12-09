package com.example.kursed.applicant.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

@Schema(description = "Паспортные сведения, которые отображаются в анкете абитуриента")
public record PassportDto(
    @Schema(description = "Серия паспорта с сохранением ведущих нулей")
    String passportSeries,
    @Schema(description = "Номер паспорта с сохранением ведущих нулей")
    String passportNumber,
    @Schema(description = "Наименование органа, выдавшего паспорт")
    String kemVidan,
    @Schema(description = "Дата выдачи паспорта")
    LocalDate dataVidachi,
    @Schema(description = "Код подразделения, выдавшего паспорт")
    String codePodrazdelenia,
    @Schema(description = "Дата рождения по паспорту")
    LocalDate birthDate,
    @Schema(description = "Адрес регистрации абитуриента")
    String address
) {}
