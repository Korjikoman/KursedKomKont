package com.example.kursed.admissions.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Schema(description = "Анкета и файлы для регистрации абитуриента или обновления его документов")
public record Profile(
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
    @Schema(description = "Имя абитуриента")
    String name,
    @Schema(description = "Фамилия абитуриента")
    String surname,
    @Schema(description = "Отчество абитуриента, если указано")
    String patronymic,
    @Schema(description = "Код пола в анкете, 1 для мужского и 2 для женского")
    @JsonProperty("Gender")
    Integer gender,
    @Schema(description = "Место рождения по паспортным данным")
    String placeOfBirth,
    @Schema(description = "Дата рождения по паспорту")
    LocalDate birthDate,
    @Schema(description = "Адрес регистрации абитуриента")
    String address,
    @Schema(description = "Номер СНИЛС для сохранения в анкете")
    String snilsNumber,
    @Schema(description = "Номер аттестата об образовании")
    String attestatNumber,
    @Schema(description = "Дата загрузки аттестата")
    LocalDate attestatUploadDate,
    @Schema(description = "Скан паспорта, прикреплённый к анкете")
    @JsonProperty("pasportFile")
    Upload passportFile,
    @Schema(description = "Скан СНИЛС, прикреплённый к анкете")
    Upload snilsFile,
    @Schema(description = "Скан аттестата, прикреплённый к анкете")
    Upload attestatFile,
    @Schema(description = "Ровно три UUID программ в порядке приоритета. Обязательно при регистрации")
    List<UUID> programPriorities,
    @Schema(description = "Результаты экзаменов. При изменении поле заменяет список, пустой массив очищает его")
    List<ExamResult> examResults
) {
    public boolean hasIdentityFields() {
        return passportSeries != null || passportNumber != null || kemVidan != null || dataVidachi != null
            || codePodrazdelenia != null || name != null || surname != null || patronymic != null
            || gender != null || placeOfBirth != null || birthDate != null || address != null || snilsNumber != null;
    }

    public boolean hasDocumentChanges() {
        return hasIdentityFields() || passportFile != null || snilsFile != null || attestatFile != null
            || attestatNumber != null || attestatUploadDate != null;
    }
}
