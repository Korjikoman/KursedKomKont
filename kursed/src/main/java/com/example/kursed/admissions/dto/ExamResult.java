package com.example.kursed.admissions.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Результат вступительного экзамена абитуриента")
public record ExamResult(
    @Schema(description = "Название предмета или вступительного испытания")
    String examType,
    @Schema(description = "Балл за экзамен от 0 до 100")
    Integer score,
    @Schema(description = "Год сдачи экзамена")
    Integer examYear
) {}
