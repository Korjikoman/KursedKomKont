package com.example.kursed.student.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(description = "Учебные сведения для карточки студента")
public record Study(
    @Schema(description = "Название факультета, на котором учится студент")
    @JsonProperty("Faculty")
    String faculty,
    @Schema(description = "Код направления подготовки")
    @JsonProperty("Napravlenie")
    String directionCode,
    @Schema(description = "Название учебной группы студента")
    String group,
    @Schema(description = "Средний балл по вступительным экзаменам")
    BigDecimal rating
) {}
