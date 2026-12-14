package com.example.kursed.admin.repository.impl;

import com.example.kursed.accountant.dto.UserData;
import com.example.kursed.admin.dto.Employee;
import com.example.kursed.admin.dto.PortalAccount;
import com.example.kursed.admin.repository.EmployeeRepository;
import com.example.kursed.security.AssignedRole;
import com.example.kursed.security.Permission;
import com.example.kursed.security.Role;
import com.example.kursed.common.Input;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class EmployeeRepositoryImpl implements EmployeeRepository {
    private final JdbcTemplate jdbc;

    private static final String INSERT_EMPLOYEE = """
        INSERT INTO public.user_account (login, password_hash) VALUES (?, ?)
        RETURNING account_id
        """;
    private static final String SELECT_EMPLOYEES = """
        SELECT a.account_id, a.login
        FROM public.user_account a
        WHERE EXISTS (
            SELECT 1 FROM public.user_role r WHERE r.account_id = a.account_id
                AND r.role_name IN ('ADMISSIONS', 'ACCOUNTANT', 'ADMIN')
        )
        """;
    private static final String SELECT_EMPLOYEE_BY_ID = SELECT_EMPLOYEES + "AND a.account_id = ?";
    private static final String SELECT_EMPLOYEE_BY_LOGIN = SELECT_EMPLOYEES + "AND a.login = ?";
    private static final String SELECT_EMPLOYEE_FOR_UPDATE = SELECT_EMPLOYEE_BY_ID + " FOR UPDATE";
    private static final String SELECT_EMPLOYEES_BY_NAME = SELECT_EMPLOYEES + """
        AND EXISTS (
            SELECT 1
            FROM public.personal_data pd
            JOIN public.passport p USING (personal_data_id)
            WHERE pd.applicant_id = a.applicant_id
              AND (?::text IS NULL OR lower(p.given_name) = lower(?))
              AND (?::text IS NULL OR lower(p.surname) = lower(?))
              AND (?::text IS NULL OR lower(p.patronymic) = lower(?))
        )
        ORDER BY a.login
        """;
    private static final String SELECT_ROLES = """
        SELECT role_name, permission FROM public.user_role
        WHERE account_id = ? ORDER BY role_name
        """;
    private static final String INSERT_ROLE = """
        INSERT INTO public.user_role (account_id, role_name, permission) VALUES (?, ?, ?)
        """;
    private static final String DELETE_EMPLOYEE_ROLES = """
        DELETE FROM public.user_role
        WHERE account_id = ? AND role_name IN ('ADMISSIONS', 'ACCOUNTANT', 'ADMIN')
        """;
    private static final String DELETE_UNUSED_EMPLOYEE_ACCOUNT = """
        DELETE FROM public.user_account a
        WHERE a.account_id = ? AND a.applicant_id IS NULL
          AND NOT EXISTS (SELECT 1 FROM public.user_role r WHERE r.account_id = a.account_id)
          AND NOT EXISTS (SELECT 1 FROM public.student s WHERE s.account_id = a.account_id)
        """;
    private static final String UPDATE_EMPLOYEE_CREDENTIALS = """
        UPDATE public.user_account
        SET login = coalesce(?, login), password_hash = coalesce(?, password_hash)
        WHERE account_id = ?
        """;
    private static final String INSERT_APPLICANT_ACCOUNT = """
        INSERT INTO public.user_account (applicant_id, login, password_hash)
        SELECT applicant_id, ?, ? FROM public.applicant WHERE applicant_id = ?
        RETURNING account_id
        """;
    private static final String SELECT_STUDENT_ACCOUNT_EXISTS = """
        SELECT EXISTS (SELECT 1 FROM public.student WHERE applicant_id = ?)
        """;
    private static final String COLUMN_ACCOUNT_ID = "account_id";
    private static final String COLUMN_LOGIN = "login";
    private static final String COLUMN_ROLE_NAME = "role_name";
    private static final String COLUMN_PERMISSION = "permission";
    private static final String EMPLOYEE_NOT_FOUND = "Сотрудник не найден";

    @Override
    public Employee insert(String login, String passwordHash, List<AssignedRole> roles) {
        UUID id = jdbc.queryForObject(INSERT_EMPLOYEE, UUID.class, login, passwordHash);
        saveRoles(id, roles);
        return new Employee(id, login, roles);
    }

    @Override
    public List<Employee> findAll(UserData userData) {
        if (userData.getUserId() != null || userData.getLogin() != null) {
            return find(userData).stream().toList();
        }
        String name = userData.getName();
        String surname = userData.getSurname();
        String patronymic = userData.getPatronymic();
        if (name == null && surname == null && patronymic == null) {
            return List.of();
        }
        return findEmployees(SELECT_EMPLOYEES_BY_NAME, name, name, surname, surname, patronymic, patronymic);
    }

    @Override
    public Optional<Employee> find(UserData userData) {
        if (userData.getUserId() != null) {
            return findEmployees(SELECT_EMPLOYEE_BY_ID, userData.getUserId()).stream().findFirst();
        }
        if (userData.getLogin() != null) {
            String login = userData.getLogin().strip().toLowerCase(Locale.ROOT);
            return findEmployees(SELECT_EMPLOYEE_BY_LOGIN, login).stream().findFirst();
        }
        return Optional.empty();
    }

    @Override
    public Optional<Employee> lock(UUID employeeId) {
        return findEmployees(SELECT_EMPLOYEE_FOR_UPDATE, employeeId).stream()
            .filter(employee -> employee.roles().stream().anyMatch(assignment -> assignment.role().isEmployee()))
            .findFirst();
    }

    @Override
    public Employee changeRoles(UUID employeeId, List<AssignedRole> roles) {
        // Блокировку аккаунта и общую транзакцию обеспечивает сервис.
        jdbc.update(DELETE_EMPLOYEE_ROLES, employeeId);
        saveRoles(employeeId, roles);
        return findEmployees(SELECT_EMPLOYEE_BY_ID, employeeId).stream().findFirst()
            .orElseThrow(() -> Input.missing(EMPLOYEE_NOT_FOUND));
    }

    @Override
    public void updateCredentials(UUID employeeId, String login, String passwordHash) {
        jdbc.update(UPDATE_EMPLOYEE_CREDENTIALS, login, passwordHash, employeeId);
    }

    @Override
    public void delete(UUID employeeId) {
        jdbc.update(DELETE_EMPLOYEE_ROLES, employeeId);
        jdbc.update(DELETE_UNUSED_EMPLOYEE_ACCOUNT, employeeId);
    }

    @Override
    public Optional<PortalAccount> insertApplicantAccount(UUID applicantId, String login, String passwordHash) {
        List<UUID> created = jdbc.query(INSERT_APPLICANT_ACCOUNT, (rs, row) ->
            rs.getObject(COLUMN_ACCOUNT_ID, UUID.class), login, passwordHash, applicantId);
        return created.stream().findFirst().map(id -> {
            saveRoles(id, List.of(new AssignedRole(Role.APPLICANT, Permission.READ_WRITE)));
            return new PortalAccount(id, applicantId, login, Role.APPLICANT);
        });
    }

    @Override
    public boolean hasStudentAccount(UUID applicantId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(SELECT_STUDENT_ACCOUNT_EXISTS, Boolean.class, applicantId));
    }

    private List<Employee> findEmployees(String sql, Object... parameters) {
        List<Employee> matches = jdbc.query(sql, (rs, row) -> new Employee(
            rs.getObject(COLUMN_ACCOUNT_ID, UUID.class), rs.getString(COLUMN_LOGIN), List.of()), parameters);
        return matches.stream().map(employee -> new Employee(
            employee.employeeId(), employee.login(), jdbc.query(SELECT_ROLES, (rs, row) -> new AssignedRole(
                Role.valueOf(rs.getString(COLUMN_ROLE_NAME)), Permission.valueOf(rs.getString(COLUMN_PERMISSION))),
                employee.employeeId()))).toList();
    }

    private void saveRoles(UUID accountId, List<AssignedRole> roles) {
        jdbc.batchUpdate(INSERT_ROLE, roles, roles.size(), (statement, assignment) -> {
            statement.setObject(1, accountId);
            statement.setString(2, assignment.role().name());
            statement.setString(3, assignment.permission().name());
        });
    }
}
