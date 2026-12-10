package com.example.kursed.admin.controller;

import com.example.kursed.accountant.dto.UserData;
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
    @PostMapping(path = "/create/employee", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    Employee create(@RequestBody Create request);

    @Operation(summary = "Получить карточку юзера")
    @GetMapping("/employees/get")
    Employee get(@RequestBody UserData userId);

    @Operation(summary = "Изменить роль или права юзера")
    @PatchMapping(path = {"/employees/change/{userId}"},
        consumes = MediaType.APPLICATION_JSON_VALUE)
    Employee changeRole(@PathVariable UUID userId, @RequestBody Change request);

    @Operation(summary = "Создать учётную запись абитуриента или студента")
    @PostMapping(path = "/portalAccount/create", consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    PortalAccount createPortalAccount(@RequestBody PortalCreate request);
}
