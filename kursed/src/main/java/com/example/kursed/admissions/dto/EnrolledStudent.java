package com.example.kursed.admissions.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.util.UUID;

@Schema(description = "Сведения о зачисленном студенте для приёмной комиссии")
public record EnrolledStudent(
    @Schema(description = "UUID студента")
    UUID studentId,
    @Schema(description = "ФИО студента")
    String fullName,
    @Schema(description = "Номер студенческого билета")
    String recordBookNumber,
    @Schema(description = "Код направления зачисления или специальности из учебных сведений")
    String directionCode,
    @Schema(description = "Название программы по записи о зачислении или учебным сведениям")
    String programName,
    @Schema(description = "Название учебной группы, если она назначена")
    String group,
    @Schema(description = "Дата зачисления студента")
    LocalDate enrollmentDate
) {}
