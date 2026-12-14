package com.example.kursed.admin.repository;

import com.example.kursed.accountant.dto.UserData;
import com.example.kursed.admin.dto.Employee;
import com.example.kursed.admin.dto.PortalAccount;
import com.example.kursed.security.AssignedRole;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EmployeeRepository {
    /** Создаёт аккаунт сотрудника и сохраняет все назначенные роли. */
    Employee insert(String login, String passwordHash, List<AssignedRole> roles);

    /** Находит:
     *  1) 1го сотрудника по ID или логину
     *  2) Всех сотрудников, у которых одинаковое ФИО (если оно задано в UserData)
     */
    List<Employee> findAll(UserData userData);

    /**
     * Находит сотрудника по его логину или account_id
     */
    Optional<Employee>  find(UserData userData);

    /** Блокирует аккаунт сотрудника до конца транзакции для смены ролей или удаления. */
    Optional<Employee> lock(UUID employeeId);

    /** Заменяет список ролей сотрудника и прав для каждой роли. */
    Employee changeRoles(UUID employeeId, List<AssignedRole> roles);

    /** Обновляет переданные значения логина и хеша пароля в аккаунте сотрудника. */
    void updateCredentials(UUID employeeId, String login, String passwordHash);

    /** Удаляет служебные роли и аккаунт без других ролей или учебных связей. */
    void delete(UUID employeeId);

    /** Создаёт аккаунт абитуриента и назначает ему доступ к порталу. */
    Optional<PortalAccount> insertApplicantAccount(UUID applicantId, String login, String passwordHash);

    /** Проверяет зачисление и наличие привязанного студенческого аккаунта. */
    boolean hasStudentAccount(UUID applicantId);
}
