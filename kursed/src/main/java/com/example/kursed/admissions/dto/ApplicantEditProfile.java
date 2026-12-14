package com.example.kursed.admissions.dto;

import com.example.kursed.applicant.dto.ApplicantProfileInfoDto;
import com.example.kursed.applicant.dto.DocumentType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Schema(description = "Текущие данные для заполнения формы редактирования абитуриента")
public record ApplicantEditProfile(
    @Schema(description = "Сохранённые данные анкеты")
    ApplicantProfileInfoDto profile,
    @Schema(description = "Сохранённая дата загрузки аттестата, если он есть")
    LocalDate attestatUploadDate,
    @Schema(description = "Имена уже загруженных сканов по типам документа")
    Map<DocumentType, String> documentNames,
    @Schema(description = "Текущие направления заявления по приоритету")
    List<AdmissionPriority> programPriorities,
    @Schema(description = "Сохранённые результаты вступительных экзаменов")
    List<ExamResult> examResults
) {}
