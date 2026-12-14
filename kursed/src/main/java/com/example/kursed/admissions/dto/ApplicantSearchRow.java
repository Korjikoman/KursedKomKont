package com.example.kursed.admissions.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Schema(description = "Найденная анкета и сведения о зачислении")
public record ApplicantSearchRow(
    @Schema(description = "UUID анкеты")
    UUID applicantId,
    @Schema(description = "Имя абитуриента")
    String name,
    @Schema(description = "Фамилия абитуриента")
    String surname,
    @Schema(description = "Отчество абитуриента")
    String patronymic,
    @Schema(description = "Серия паспорта")
    String passportSeries,
    @Schema(description = "Номер паспорта")
    String passportNumber,
    @Schema(description = "СНИЛС")
    String snilsNumber,
    @Schema(description = "UUID студенческой записи, если абитуриент зачислялся")
    UUID studentId,
    @Schema(description = "Номер студенческого билета, если он выдан")
    String recordBookNumber,
    @Schema(description = "Сохраняется ли у аккаунта роль студента")
    boolean activeStudent
) {}
