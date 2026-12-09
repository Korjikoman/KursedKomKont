package com.example.kursed.admin.controller;

import com.example.kursed.admin.dto.Change;
import com.example.kursed.admin.dto.Create;
import com.example.kursed.admin.dto.Employee;
import com.example.kursed.admin.dto.PortalAccount;
import com.example.kursed.admin.dto.PortalCreate;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Tag(name = "Администратор")
@RequestMapping("/admin")
public interface EmployeeController {
    @Operation(summary = "Создать сотрудника и назначить ему роль")
    @PostMapping(path = "/employees", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    Employee create(@RequestBody Create request);

    @Operation(summary = "Получить карточку сотрудника")
    @GetMapping("/employees/{employeeId}")
    Employee get(@PathVariable UUID employeeId);

    @Operation(summary = "Получить действующую роль и права")
    @GetMapping("/employees/{employeeId}/role")
    Employee getRole(@PathVariable UUID employeeId);

    @Operation(summary = "Изменить роль или права сотрудника")
    @PatchMapping(path = {"/employees/{employeeId}", "/employees/{employeeId}/role"},
        consumes = MediaType.APPLICATION_JSON_VALUE)
    Employee changeRole(@PathVariable UUID employeeId, @RequestBody Change request);

    @Operation(summary = "Создать учётную запись для существующего абитуриента или студента")
    @PostMapping(path = "/portal-accounts", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    PortalAccount createPortalAccount(@RequestBody PortalCreate request);
}
