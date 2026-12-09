package com.example.kursed.applicant.dto;

import com.example.kursed.utils.dto.FileResponseDto;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.Map;

@Schema(description = "Анкета для просмотра личных данных, баллов и приложенных документов абитуриента")
public record ApplicantProfileInfoDto(
    @Schema(description = "Паспортные данные, которые выдаются отдельными полями анкеты")
    @JsonUnwrapped
    PassportDto passport,
    @Schema(description = "Имя абитуриента")
    String name,
    @Schema(description = "Фамилия абитуриента")
    String surname,
    @Schema(description = "Отчество абитуриента, если указано")
    String patronymic,
    @Schema(description = "Код пола в анкете, 1 для мужского и 2 для женского")
    Integer gender,
    @Schema(description = "Место рождения по паспортным данным")
    String placeOfBirth,
    @Schema(description = "Номер страхового свидетельства СНИЛС")
    String snils,
    @Schema(description = "Номер аттестата об образовании")
    String attestatNumber,
    @Schema(description = "Средний балл абитуриента по результатам экзаменов")
    BigDecimal rating,
    @Schema(description = "Скан паспорта, прикреплённый к анкете")
    FileResponseDto passportFile,
    @Schema(description = "Скан СНИЛС, прикреплённый к анкете")
    FileResponseDto snilsFile,
    @Schema(description = "Скан аттестата, прикреплённый к анкете")
    FileResponseDto attestatFile
) {
    public ApplicantProfileInfoDto withFiles(Map<DocumentType, FileResponseDto> files) {
        return new ApplicantProfileInfoDto(passport, name, surname, patronymic, gender, placeOfBirth, snils,
            attestatNumber, rating, files.get(DocumentType.PASSPORT), files.get(DocumentType.SNILS),
            files.get(DocumentType.CERTIFICATE));
    }
}
