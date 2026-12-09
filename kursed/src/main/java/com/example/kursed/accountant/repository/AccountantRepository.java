package com.example.kursed.accountant.repository;

import com.example.kursed.accountant.dto.Contract;
import com.example.kursed.accountant.dto.StudentRow;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AccountantRepository {
    /** Читает последний подходящий договор студента из базы. */
    Optional<Contract> findContract(UUID studentId, String directionCode);

    /** Читает данные для отчёта, включая баллы и оплату студентов за текущий год. */
    List<StudentRow> listStudents(String specialityCode);
}
