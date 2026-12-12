package com.example.kursed.accountant.controller;

import com.example.kursed.accountant.dto.*;
import com.example.kursed.student.dto.StudentsDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Бухгалтер")
@RequestMapping("/accountant")
public interface AccountantController {

    @Operation(summary = "Получить реквизиты договора об оплате",
        description = "В studentId передаётся UUID или номер студенческого билета. Без directionCode выбирается последний договор.")
    @GetMapping("/documents/payment/{studentId}")
    Contract getContract(@PathVariable String studentId, @RequestParam(required = false) String studentNumber,
                         @RequestParam(required = false) String directionCode,
                         @Parameter(hidden = true) @RequestBody(required = false) ContractSelector body);

    @Operation(summary = "Получить список студентов",
        description = "specialityCode - код специальности. Без фильтра возвращаются все студенты.")
    @GetMapping({"/report/allStudentsBySpeciality"})
    StudentsDto getStudents(@RequestParam(required = false) SpecialtySelector specialityCode);

    @Operation(summary = "Получить список студентов с просроченной задолженностью",
        description = "Фильтр specialityCode необязателен. Список отсортирован по сумме задолженности.")
    @GetMapping("/report/debtStudents")
    DebtorsDto getDebtors(@RequestParam(required = false) SpecialtySelector specialityCode);

    @Operation(summary = "Доход за период")
    @GetMapping("/income")
    IncomeFinanceDto getIncomeByPeriod(@RequestBody PeriodDto period);


}
