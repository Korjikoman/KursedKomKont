package com.example.kursed.accountant.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Дополнительные параметры поиска договора студента")
public record ContractSelector(
    @Schema(description = "Номер студенческого билета")
    String studentNumber,
    @Schema(description = "Код направления подготовки для поиска договора")
    String directionCode
) {}
