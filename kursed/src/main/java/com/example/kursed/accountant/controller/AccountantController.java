package com.example.kursed.accountant.controller;

import com.example.kursed.accountant.dto.Contract;
import com.example.kursed.accountant.dto.ContractSelector;
import com.example.kursed.accountant.dto.Debtor;
import com.example.kursed.accountant.dto.SpecialtySelector;
import com.example.kursed.accountant.dto.StudentRow;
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
        description = "specialityCode текстовый код специальности. Без фильтра возвращаются все студенты.")
    @GetMapping({"report/allStudentsBySpeciality"})
    List<StudentRow> getStudents(@RequestParam(required = false) SpecialtySelector specialityCode);

    @Operation(summary = "Получить список студентов с просроченной задолженностью",
        description = "Фильтр specialityCode необязателен. Список отсортирован по сумме задолженности.")
    @GetMapping("/report/debtStudents")
    List<Debtor> getDebtors(@RequestParam(required = false) SpecialtySelector specialityCode);
}
