package com.example.kursed.student.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Дополнительный параметр для сверки номера студенческого билета")
public record Selector(
    @Schema(description = "Номер студенческого билета для сверки студента")
    String studentNumber
) {}
