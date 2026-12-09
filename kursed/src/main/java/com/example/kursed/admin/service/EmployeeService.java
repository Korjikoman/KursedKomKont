package com.example.kursed.admin.service;

import com.example.kursed.admin.dto.Change;
import com.example.kursed.admin.dto.Create;
import com.example.kursed.admin.dto.Employee;
import com.example.kursed.admin.dto.PortalAccount;
import com.example.kursed.admin.dto.PortalCreate;

import java.util.UUID;

public interface EmployeeService {
    /** Проверяет логин и роль, хеширует пароль и создаёт сотрудника. */
    Employee create(Create request);

    /** Находит сотрудника для просмотра карточки. */
    Employee get(UUID employeeId);

    /** Меняет указанные роль или права с сохранением остальных данных сотрудника. */
    Employee changeRole(UUID employeeId, Change request);

    /** Привязывает учётную запись портала к существующему абитуриенту или зачисленному студенту. */
    PortalAccount createPortalAccount(PortalCreate request);
}
