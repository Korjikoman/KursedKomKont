package com.example.kursed.admissions.controller;

import com.example.kursed.admissions.dto.*;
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
    @PostMapping("/add/{applicantId}")
    MessageResponse addCertificate(@PathVariable UUID applicantId, @RequestBody Certificate request);

    @Operation(summary = "Заменить данные и файлы")
    @PutMapping("/edit/{applicantId}")
    MessageResponse replace(@PathVariable UUID applicantId, @RequestBody Profile request);

    @Operation(summary = "Обновить указанные поля или файлы абитуриента")
    @PatchMapping("/edit/{applicantId}")
    MessageResponse patch(@PathVariable UUID applicantId, @RequestBody Profile request);

    @Operation(summary = "Перевести абитуриента в статус студента")
    @PostMapping("/changeStatus")
    StudentIdDto patch(@RequestBody ChangeApplicantStatusDto request);

    @Operation(summary= "Отчислить студента")
    @PostMapping("/expel")
    ExpelStudentDto patch(@RequestBody StudentIdDto request);
}
