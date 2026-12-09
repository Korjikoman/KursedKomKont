package com.example.kursed.admissions.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Файл для загрузки в анкету вместе с его метаданными")
public record Upload(
    @Schema(description = "Имя файла для отображения и сохранения")
    String filename,
    @Schema(description = "MIME-тип содержимого файла")
    String contentType,
    @Schema(description = "Размер декодированного файла в байтах, если передан клиентом")
    Long size,
    @Schema(description = "Содержимое файла в Base64", type = "string", format = "byte")
    byte[] content
) {}
