package com.example.kursed.admin.controller.impl;

import com.example.kursed.accountant.dto.UserData;
import com.example.kursed.admin.controller.EmployeeController;
import com.example.kursed.admin.dto.Change;
import com.example.kursed.admin.dto.Create;
import com.example.kursed.admin.dto.Employee;
import com.example.kursed.admin.dto.EmployeeCredentialsUpdate;
import com.example.kursed.admin.dto.PortalAccount;
import com.example.kursed.admin.dto.PortalCreate;
import com.example.kursed.admin.service.EmployeeService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class EmployeeControllerImpl implements EmployeeController {
    private final EmployeeService employees;

    @Override
    public Employee create(Create request) {
        return employees.create(request);
    }

    @Override
    public Employee get(UserData userData) {
        return employees.get(userData);
    }

    @Override
    public Employee lookup(UserData userData) {
        return employees.get(userData);
    }

    @Override
    public Employee changeRole(Change request) {
        return employees.changeRole(request);
    }

    @Override
    public Employee updateCredentials(UUID employeeId, EmployeeCredentialsUpdate request) {
        return employees.updateCredentials(employeeId, request);
    }

    @Override
    public void delete(UUID employeeId) {
        employees.delete(employeeId);
    }

    @Override
    public PortalAccount createPortalAccount(PortalCreate request) {
        return employees.createPortalAccount(request);
    }
}
