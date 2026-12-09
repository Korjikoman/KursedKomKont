package com.example.kursed.admissions.controller;

import com.example.kursed.admissions.dto.Certificate;
import com.example.kursed.admissions.dto.Profile;
import com.example.kursed.common.MessageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Tag(name = "Приёмная комиссия")
@RequestMapping(path = "/applicant/documents", consumes = MediaType.APPLICATION_JSON_VALUE)
public interface DocumentController {
    @Operation(summary = "Зарегистрировать абитуриента и сохранить его документы")
    @PostMapping("/baseAdd")
    @ResponseStatus(HttpStatus.CREATED)
    MessageResponse register(@RequestBody Profile request);

    @Operation(summary = "Добавить основные документы по UUID абитуриента")
    @PostMapping("/baseAdd/{studentId}")
    MessageResponse addBase(@PathVariable UUID studentId, @RequestBody Profile request);

    @Operation(summary = "Добавить аттестат абитуриента")
    @PostMapping("/add/{studentId}")
    MessageResponse addCertificate(@PathVariable UUID studentId, @RequestBody Certificate request);

    @Operation(summary = "Заменить основные данные и переданные файлы")
    @PutMapping("/edit/{studentId}")
    MessageResponse replace(@PathVariable UUID studentId, @RequestBody Profile request);

    @Operation(summary = "Обновить указанные поля или файлы абитуриента")
    @PatchMapping("/edit/{studentId}")
    MessageResponse patch(@PathVariable UUID studentId, @RequestBody Profile request);
}
