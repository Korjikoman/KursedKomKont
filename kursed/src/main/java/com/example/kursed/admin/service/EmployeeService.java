package com.example.kursed.admin.service;

import com.example.kursed.accountant.dto.UserData;
import com.example.kursed.admin.dto.Change;
import com.example.kursed.admin.dto.Create;
import com.example.kursed.admin.dto.Employee;
import com.example.kursed.admin.dto.PortalAccount;
import com.example.kursed.admin.dto.PortalCreate;

import java.util.List;
import java.util.UUID;

public interface EmployeeService {
    /** Проверяет логин и роль, хеширует пароль и создаёт сотрудника. */
    Employee create(Create request);

    /** Находит сотрудника для просмотра карточки. */
    Employee get(UserData userData);

    /** Находит всех подходящих сотрудников. */
    List<Employee> getAll(UserData userData);

    /** Меняет указанные роль или права с сохранением остальных данных сотрудника. */
    Employee changeRole(Change request);

    /** Привязывает учётную запись портала к существующему абитуриенту или зачисленному студенту. */
    PortalAccount createPortalAccount(PortalCreate request);
}
