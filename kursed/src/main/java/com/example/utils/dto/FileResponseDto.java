package com.example.kursed.utils.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record FileResponseDto(
    @Schema(description = "Название файла")
    String filename,

    @Schema(description = "Mime-тип файла")
    String contentType,

    @Schema(description = "Размер файла в байтах")
    long size,

    @Schema(description = "Содержание файла, закодированное в Base64")
    byte[] content
) {}
