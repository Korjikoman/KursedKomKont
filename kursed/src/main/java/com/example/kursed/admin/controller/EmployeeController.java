package com.example.kursed.admin.controller;

import com.example.kursed.accountant.dto.UserData;
import com.example.kursed.admin.dto.Change;
import com.example.kursed.admin.dto.Create;
import com.example.kursed.admin.dto.Employee;
import com.example.kursed.admin.dto.EmployeeCredentialsUpdate;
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
    @PostMapping(path = "/create/employee", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    Employee create(@RequestBody Create request);

    @Operation(summary = "Получить данные о сотруднике")
    @GetMapping("/employees/get")
    Employee get(@RequestBody UserData userData);

    @Operation(summary = "Найти сотрудника по UUID или логину из браузера")
    @PostMapping(path = "/employees/get", consumes = MediaType.APPLICATION_JSON_VALUE)
    Employee lookup(@RequestBody UserData userData);

    @Operation(summary = "Изменить роль юзера")
    @PatchMapping(path = {"/employees/change/"},
        consumes = MediaType.APPLICATION_JSON_VALUE)
    Employee changeRole(@RequestBody Change request);

    @Operation(summary = "Изменить логин или пароль сотрудника по UUID")
    @PatchMapping(path = "/employees/{employeeId}/credentials", consumes = MediaType.APPLICATION_JSON_VALUE)
    Employee updateCredentials(@PathVariable UUID employeeId, @RequestBody EmployeeCredentialsUpdate request);

    @Operation(summary = "Удалить сотрудника по UUID")
    @DeleteMapping("/employees/{employeeId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable UUID employeeId);

    @Operation(summary = "Создать учётную запись абитуриента или студента")
    @PostMapping(path = "/portalAccount/create", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    PortalAccount createPortalAccount(@RequestBody PortalCreate request);
}
