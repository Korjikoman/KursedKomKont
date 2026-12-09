package com.example.kursed.student.dto;

import com.example.kursed.utils.dto.FileResponseDto;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "StudyCertificateResponse", description = "Ответ со справкой об обучении, которую можно сохранить как файл")
public record Certificate(
    @Schema(description = "HTML-файл справки с данными студента")
    FileResponseDto certificate
) {}
