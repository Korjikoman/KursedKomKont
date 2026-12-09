package com.example.kursed.utils.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Файл, который API возвращает в JSON вместе с метаданными")
public record FileResponseDto(
    @Schema(description = "Имя файла для отображения и сохранения")
    String filename,
    @Schema(description = "MIME-тип содержимого файла")
    String contentType,
    @Schema(description = "Размер файла после декодирования в байтах")
    long size,
    @Schema(description = "Содержимое файла в Base64", type = "string", format = "byte")
    byte[] content
) {}
