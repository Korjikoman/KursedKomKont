package com.example.kursed.admin.service.impl;

import com.example.kursed.accountant.dto.UserData;
import com.example.kursed.admin.dto.Change;
import com.example.kursed.admin.dto.Create;
import com.example.kursed.admin.dto.Employee;
import com.example.kursed.admin.dto.EmployeeCredentialsUpdate;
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
import org.springframework.dao.DuplicateKeyException;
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
    private static final String EMPLOYEE_SELECTOR_REQUIRED = "Укажите UUID или логин сотрудника";
    private static final String ROLE_OR_PERMISSION_REQUIRED = "Укажите role, permission или полный список roles";
    private static final String NEW_CREDENTIALS_REQUIRED = "Укажите новый логин или пароль";
    private static final String LOGIN_TAKEN = "Этот логин уже используется";
    private static final String PORTAL_ACCOUNT_DETAILS_REQUIRED = "Укажите applicantId и роль APPLICANT или STUDENT";
    private static final String PORTAL_APPLICANT_NOT_FOUND = "Абитуриент или зачисленный студент не найден";
    private static final String INVALID_EMPLOYEE_ROLE = "Для сотрудника укажите роль ADMISSIONS, ACCOUNTANT или ADMIN";
    private static final String EMPTY_ROLES = "У сотрудника должна быть хотя бы одна роль";
    private static final String DUPLICATE_ROLE = "Каждая роль может быть назначена только один раз";
    private static final String AMBIGUOUS_ROLES = "Для нескольких ролей передайте полный список roles с правами";
    private static final String MIXED_ROLE_INPUT = "Передайте roles либо поля role и permission";
    private static final String STUDENT_ACCOUNT_EXISTS = "У студента уже есть аккаунт, связанный через student.account_id";
    private static final int SINGLE_ROLE_COUNT = 1;

    private final EmployeeRepository employeesRepository;
    private final PasswordEncoder passwords;

    @Override
    @Transactional
    public Employee create(Create request) {
        List<AssignedRole> roles = requestedRoles(request.roles(), request.permission());
        return employeesRepository.insert(AccountCredentials.login(request.login()),
            passwords.encode(AccountCredentials.password(request.password())), roles);
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Employee get(UserData userData) {
        if (userData == null) {
            throw Input.invalid(EMPLOYEE_SELECTOR_REQUIRED);
        }
        return employeesRepository.find(userData).orElseThrow(() -> Input.missing(EMPLOYEE_NOT_FOUND));
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public List<Employee> getAll(UserData userData) {
        return employeesRepository.findAll(userData);
    }


    @Override
    @Transactional
    public Employee changeRole(Change request) {
        UUID employeeId = get(request.userData()).employeeId();
        Employee employee = employeesRepository.lock(employeeId).orElseThrow(() -> Input.missing(EMPLOYEE_NOT_FOUND));
        if (request.roles() != null) {
            if (request.role() != null || request.permission() != null) {
                throw Input.invalid(MIXED_ROLE_INPUT);
            }
            return employeesRepository.changeRoles(employeeId, requestedRoles(request.roles(), null));
        }
        if (request.role() == null && request.permission() == null) {
            throw Input.invalid(ROLE_OR_PERMISSION_REQUIRED);
        }
        if (employee.roles().size() != SINGLE_ROLE_COUNT) {
            throw Input.invalid(AMBIGUOUS_ROLES);
        }
        AssignedRole current = employee.roles().getFirst();
        AssignedRole replacement = new AssignedRole(
            request.role() == null ? current.role() : request.role(),
            request.permission() == null ? current.permission() : request.permission());
        return employeesRepository.changeRoles(employeeId, requestedRoles(List.of(replacement), null));
    }

    @Override
    @Transactional
    public Employee updateCredentials(UUID employeeId, EmployeeCredentialsUpdate request) {
        if (request.login() == null && request.password() == null) {
            throw Input.invalid(NEW_CREDENTIALS_REQUIRED);
        }
        String login = request.login() == null ? null : AccountCredentials.login(request.login());
        String passwordHash = request.password() == null ? null : passwords.encode(AccountCredentials.password(request.password()));
        Employee employee = employeesRepository.lock(employeeId).orElseThrow(() -> Input.missing(EMPLOYEE_NOT_FOUND));
        try {
            employeesRepository.updateCredentials(employeeId, login, passwordHash);
        } catch (DuplicateKeyException ignored) {
            throw Input.conflict(LOGIN_TAKEN);
        }
        return new Employee(employeeId, Input.orElse(login, employee.login()), employee.roles());
    }

    @Override
    @Transactional
    public void delete(UUID employeeId) {
        employeesRepository.lock(employeeId).orElseThrow(() -> Input.missing(EMPLOYEE_NOT_FOUND));
        employeesRepository.delete(employeeId);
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
            if (employeesRepository.hasStudentAccount(request.applicantId())) {
                throw Input.conflict(STUDENT_ACCOUNT_EXISTS);
            }
            throw Input.missing(PORTAL_APPLICANT_NOT_FOUND);
        }
        return employeesRepository.insertApplicantAccount(request.applicantId(), login, passwords.encode(password))
            .orElseThrow(() -> Input.missing(PORTAL_APPLICANT_NOT_FOUND));
    }

    private List<AssignedRole> requestedRoles(List<AssignedRole> roles, Permission permission) {
        if (roles == null || roles.isEmpty()) {
            throw Input.invalid(EMPTY_ROLES);
        }
        Permission defaultPermission = permission == null ? Permission.READ_WRITE : permission;
        Set<Role> seen = new HashSet<>();
        return roles.stream().map(assignment -> {
            if (assignment == null || assignment.role() == null || !assignment.role().isEmployee()) {
                throw Input.invalid(INVALID_EMPLOYEE_ROLE);
            }
            if (!seen.add(assignment.role())) {
                throw Input.invalid(DUPLICATE_ROLE);
            }
            return new AssignedRole(assignment.role(),
                assignment.permission() == null ? defaultPermission : assignment.permission());
        }).toList();
    }
}
