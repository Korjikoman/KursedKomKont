package com.example.kursed.accountant.repository;

import com.example.kursed.accountant.dto.Contract;
import com.example.kursed.accountant.dto.SignedContract;
import com.example.kursed.payment.dto.PaymentPeriodicity;
import com.example.kursed.student.dto.StudentRow;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AccountantRepository {
    /** Читает последний подходящий договор студента из базы. */
    Optional<Contract> findContract(UUID studentId, String directionCode);

    /** Блокирует студенческую запись до заключения договора. */
    boolean lockActiveStudent(UUID studentId);

    /** Проверяет наличие договора у студента. */
    boolean hasContract(UUID studentId);

    /** Создаёт договор по образцу для программы и набора студента. */
    Optional<SignedContract> insertContract(UUID studentId, PaymentPeriodicity paymentPeriodicity);

    /** Возвращает действующих студентов, при необходимости фильтрует по наличию договора. */
    List<StudentRow> listActiveStudents(String specialityCode, Boolean hasContract);
}
