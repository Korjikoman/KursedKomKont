package com.example.kursed.accountant.service;

import com.example.kursed.accountant.dto.Contract;
import com.example.kursed.accountant.dto.Debtor;
import com.example.kursed.accountant.dto.SignedContract;
import com.example.kursed.payment.dto.PaymentPeriodicity;
import com.example.kursed.student.dto.StudentRow;

import java.util.List;
import java.util.UUID;

public interface AccountantService {
    /** Находит договор студента с учётом направления, если оно задано. */
    Contract getContract(String studentId, String studentNumber, String directionCode);

    /** Заключает договор для действующего студента по программе его зачисления. */
    SignedContract signContract(UUID studentId, PaymentPeriodicity paymentPeriodicity);

    /** Готовит отчёт по студентам и их оплате за год, при необходимости фильтрует по специальности. */
    List<StudentRow> getStudents(String specialityCode);

    /** Возвращает список действующих студентов с указанным статусом договора. */
    List<StudentRow> getStudentsByContract(String specialityCode, boolean hasContract);

    /** Возвращает действующих студентов с остатком к оплате, начиная с наибольшей рассчитанной просрочки. */
    List<Debtor> getDebtors(String specialityCode);
    List<Debtor> getDebtors();
}
