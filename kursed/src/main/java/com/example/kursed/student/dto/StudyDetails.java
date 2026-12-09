package com.example.kursed.student.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "ФИО и учебные сведения для формирования отчёта или справки")
public record StudyDetails(
    @Schema(description = "Фамилия, имя и отчество для печатного документа")
    String fullName,
    @Schema(description = "Факультет, направление, группа и средний балл студента")
    Study study
) {}
