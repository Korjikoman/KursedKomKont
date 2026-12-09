package com.example.kursed.admin.service.impl;

import com.example.kursed.admin.dto.Change;
import com.example.kursed.admin.dto.Create;
import com.example.kursed.admin.dto.Employee;
import com.example.kursed.admin.dto.PortalAccount;
import com.example.kursed.admin.dto.PortalCreate;
import com.example.kursed.admin.repository.EmployeeRepository;
import com.example.kursed.admin.service.EmployeeService;
import com.example.kursed.common.Input;
import com.example.kursed.security.AccountCredentials;
import com.example.kursed.security.AssignedRole;
import com.example.kursed.security.Permission;
import com.example.kursed.security.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EmployeeServiceImpl implements EmployeeService {
    private static final String EMPLOYEE_NOT_FOUND = "Сотрудник не найден";
    private static final String ROLE_OR_PERMISSION_REQUIRED = "Укажите role, permission или полный список roles";
    private static final String PORTAL_ACCOUNT_DETAILS_REQUIRED = "Укажите applicantId и роль APPLICANT или STUDENT";
    private static final String PORTAL_APPLICANT_NOT_FOUND = "Абитуриент или зачисленный студент не найден";
    private static final String INVALID_EMPLOYEE_ROLE = "Для сотрудника укажите роль ADMISSIONS, ACCOUNTANT или ADMIN";
    private static final String EMPTY_ROLES = "У сотрудника должна быть хотя бы одна роль";
    private static final String DUPLICATE_ROLE = "Каждая роль может быть назначена только один раз";
    private static final String AMBIGUOUS_ROLES = "Для нескольких ролей передайте полный список roles с правами";
    private static final String MIXED_ROLE_INPUT = "Передайте roles либо поля role и permission";
    private static final String STUDENT_ACCOUNT_EXISTS = "У студента уже есть аккаунт, связанный через student.account_id";
    private static final int SINGLE_ROLE_COUNT = 1;

    private final EmployeeRepository employees;
    private final PasswordEncoder passwords;

    @Override
    @Transactional
    public Employee create(Create request) {
        List<AssignedRole> roles = requestedRoles(request.role(), request.permission(), request.roles());
        return employees.insert(AccountCredentials.login(request.login()),
            passwords.encode(AccountCredentials.password(request.password())), roles);
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Employee get(UUID employeeId) {
        return employees.find(employeeId).orElseThrow(() -> Input.missing(EMPLOYEE_NOT_FOUND));
    }

    @Override
    @Transactional
    public Employee changeRole(UUID employeeId, Change request) {
        Employee employee = employees.lock(employeeId).orElseThrow(() -> Input.missing(EMPLOYEE_NOT_FOUND));
        if (request.roles() != null) {
            return employees.changeRoles(employeeId, requestedRoles(request.role(), request.permission(), request.roles()));
        }
        if (request.role() == null && request.permission() == null) {
            throw Input.invalid(ROLE_OR_PERMISSION_REQUIRED);
        }
        if (employee.roles().size() != SINGLE_ROLE_COUNT) {
            throw Input.invalid(AMBIGUOUS_ROLES);
        }
        AssignedRole current = employee.roles().getFirst();
        return employees.changeRoles(employeeId, requestedRoles(
            request.role() == null ? current.role() : request.role(),
            request.permission() == null ? current.permission() : request.permission(), null));
    }

    @Override
    @Transactional
    public PortalAccount createPortalAccount(PortalCreate request) {
        if (request.applicantId() == null || (request.role() != Role.APPLICANT && request.role() != Role.STUDENT)) {
            throw Input.invalid(PORTAL_ACCOUNT_DETAILS_REQUIRED);
        }
        String login = AccountCredentials.login(request.login());
        String password = AccountCredentials.password(request.password());
        if (request.role() == Role.STUDENT) {
            if (employees.hasStudentAccount(request.applicantId())) {
                throw Input.conflict(STUDENT_ACCOUNT_EXISTS);
            }
            throw Input.missing(PORTAL_APPLICANT_NOT_FOUND);
        }
        return employees.insertApplicantAccount(request.applicantId(), login, passwords.encode(password))
            .orElseThrow(() -> Input.missing(PORTAL_APPLICANT_NOT_FOUND));
    }

    private List<AssignedRole> requestedRoles(Role role, Permission permission, List<AssignedRole> roles) {
        if (roles != null && (role != null || permission != null)) {
            throw Input.invalid(MIXED_ROLE_INPUT);
        }
        List<AssignedRole> selected = roles == null ? List.of(new AssignedRole(role, permission)) : roles;
        if (selected.isEmpty()) {
            throw Input.invalid(EMPTY_ROLES);
        }
        Set<Role> seen = new HashSet<>();
        return selected.stream().map(assignment -> {
            if (assignment == null || assignment.role() == null || !assignment.role().isEmployee()) {
                throw Input.invalid(INVALID_EMPLOYEE_ROLE);
            }
            if (!seen.add(assignment.role())) {
                throw Input.invalid(DUPLICATE_ROLE);
            }
            return new AssignedRole(assignment.role(),
                assignment.permission() == null ? Permission.READ_WRITE : assignment.permission());
        }).toList();
    }
}
