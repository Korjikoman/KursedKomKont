package com.example.kursed.student.controller;

import com.example.kursed.student.dto.Certificate;
import com.example.kursed.student.dto.PaymentReport;
import com.example.kursed.student.dto.Program;
import com.example.kursed.student.dto.Selector;
import com.example.kursed.student.dto.Study;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Студент", description = "В studentId передаётся UUID студента или номер студенческого билета")
@RequestMapping("/student")
public interface StudentController {
    @Operation(summary = "Получить отчёт по оплате обучения")
    @GetMapping("/{studentId}/documents/payment")
    PaymentReport getPaymentReport(@PathVariable String studentId,
                                   @RequestParam(required = false) String studentNumber,
                                   @Parameter(hidden = true) @RequestBody(required = false) Selector body);

    @Operation(summary = "Получить факультет, направление, группу и средний балл")
    @GetMapping("/info/{studentId}")
    Study getStudyInfo(@PathVariable String studentId, @RequestParam(required = false) String studentNumber,
                       @Parameter(hidden = true) @RequestBody(required = false) Selector body);

    @Operation(summary = "Сформировать справку об обучении", description = "HTML-файл возвращается в JSON как Base64.")
    @GetMapping("/{studentId}/documents/certificate")
    Certificate getCertificate(@PathVariable String studentId, @RequestParam(required = false) String studentNumber,
                               @Parameter(hidden = true) @RequestBody(required = false) Selector body);

    @Operation(summary = "Получить образовательную программу студента")
    @GetMapping("/{studentId}/program")
    Program getProgram(@PathVariable String studentId);
}
