package com.example.kursed.admissions.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

@Schema(name = "ApplicantCertificateRequest", description = "Данные для добавления аттестата к анкете абитуриента")
public record Certificate(
    @Schema(description = "Номер аттестата об образовании")
    String attestatNumber,
    @Schema(description = "Дата загрузки аттестата")
    LocalDate attestatUploadDate,
    @Schema(description = "Скан аттестата, если он приложен")
    Upload attestatFile
) {}
