package com.example.kursed.admissions.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

@Schema(description = "Проверенные паспортные данные и СНИЛС, подготовленные для записи в базу")
public record Identity(
    @Schema(description = "Нормализованная серия паспорта с ведущими нулями")
    String series,
    @Schema(description = "Нормализованный номер паспорта с ведущими нулями")
    String number,
    @Schema(description = "Орган, выдавший паспорт")
    String issuedBy,
    @Schema(description = "Дата выдачи паспорта")
    LocalDate issueDate,
    @Schema(description = "Код подразделения, выдавшего паспорт")
    String subdivisionCode,
    @Schema(description = "Имя абитуриента")
    String name,
    @Schema(description = "Фамилия абитуриента")
    String surname,
    @Schema(description = "Отчество абитуриента, если указано")
    String patronymic,
    @Schema(description = "Дата рождения по паспорту")
    LocalDate birthDate,
    @Schema(description = "Адрес регистрации абитуриента")
    String address,
    @Schema(description = "Код пола в анкете, 1 для мужского и 2 для женского")
    Short gender,
    @Schema(description = "Место рождения по паспортным данным")
    String placeOfBirth,
    @Schema(description = "Номер СНИЛС в формате для хранения")
    String snils
) {}
