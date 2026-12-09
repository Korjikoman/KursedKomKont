package com.example.kursed.student.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.UUID;

@Schema(description = "Найденная запись зачисленного студента для проверки доступа и поиска его данных")
public record Student(
    @Schema(description = "UUID студента для поиска его сведений и договоров")
    UUID id,
    @Schema(description = "UUID учётной записи, которой принадлежит студенческая запись")
    UUID accountId,
    @Schema(description = "Номер студенческого билета для сверки со значением запроса")
    String recordBookNumber
) {}
