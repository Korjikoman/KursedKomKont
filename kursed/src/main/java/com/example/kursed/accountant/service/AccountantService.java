package com.example.kursed.accountant.service;

import com.example.kursed.accountant.dto.Contract;
import com.example.kursed.accountant.dto.Debtor;
import com.example.kursed.student.dto.StudentRow;

import java.util.List;

public interface AccountantService {
    /** Находит договор студента с учётом направления, если оно задано. */
    Contract getContract(String studentId, String studentNumber, String directionCode);

    /** Готовит отчёт по студентам и их оплате за год, при необходимости фильтрует по специальности. */
    List<StudentRow> getStudents(String specialityCode);

    /** Рассчитывает просрочку и сортирует должников по убыванию долга. */
    List<Debtor> getDebtors(String specialityCode);
    List<Debtor> getDebtors();
}
