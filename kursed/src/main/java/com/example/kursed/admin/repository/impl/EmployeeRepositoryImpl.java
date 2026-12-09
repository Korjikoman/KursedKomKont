package com.example.kursed.admin.repository.impl;

import com.example.kursed.admin.dto.Employee;
import com.example.kursed.admin.dto.PortalAccount;
import com.example.kursed.admin.repository.EmployeeRepository;
import com.example.kursed.security.AssignedRole;
import com.example.kursed.security.Permission;
import com.example.kursed.security.Role;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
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
    private static final String SELECT_EMPLOYEE = """
        SELECT a.account_id, a.login
        FROM public.user_account a
        WHERE a.account_id = ? AND EXISTS (
            SELECT 1 FROM public.user_role r WHERE r.account_id = a.account_id
                AND r.role_name IN ('ADMISSIONS', 'ACCOUNTANT', 'ADMIN')
        )
        """;
    private static final String SELECT_EMPLOYEE_FOR_UPDATE = SELECT_EMPLOYEE + " FOR UPDATE";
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

    @Override
    public Employee insert(String login, String passwordHash, List<AssignedRole> roles) {
        UUID id = jdbc.queryForObject(INSERT_EMPLOYEE, UUID.class, login, passwordHash);
        saveRoles(id, roles);
        return new Employee(id, login, roles);
    }

    @Override
    public Optional<Employee> find(UUID employeeId) {
        return find(SELECT_EMPLOYEE, employeeId);
    }

    @Override
    public Optional<Employee> lock(UUID employeeId) {
        return find(SELECT_EMPLOYEE_FOR_UPDATE, employeeId);
    }

    @Override
    public Employee changeRoles(UUID employeeId, List<AssignedRole> roles) {
        // Блокировку аккаунта и общую транзакцию обеспечивает сервис.
        jdbc.update(DELETE_EMPLOYEE_ROLES, employeeId);
        saveRoles(employeeId, roles);
        return find(employeeId).orElseThrow();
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

    private Optional<Employee> find(String sql, UUID employeeId) {
        List<Employee> matches = jdbc.query(sql, (rs, row) -> new Employee(
            rs.getObject(COLUMN_ACCOUNT_ID, UUID.class), rs.getString(COLUMN_LOGIN), List.of()), employeeId);
        return matches.stream().findFirst().map(employee -> new Employee(
            employee.employeeId(), employee.login(), jdbc.query(SELECT_ROLES, (rs, row) -> new AssignedRole(
                Role.valueOf(rs.getString(COLUMN_ROLE_NAME)), Permission.valueOf(rs.getString(COLUMN_PERMISSION))),
                employeeId)));
    }

    private void saveRoles(UUID accountId, List<AssignedRole> roles) {
        jdbc.batchUpdate(INSERT_ROLE, roles, roles.size(), (statement, assignment) -> {
            statement.setObject(1, accountId);
            statement.setString(2, assignment.role().name());
            statement.setString(3, assignment.permission().name());
        });
    }
}
