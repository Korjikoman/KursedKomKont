package com.example.kursed.student.service;

import com.example.kursed.student.dto.Certificate;
import com.example.kursed.student.dto.PaymentReport;
import com.example.kursed.student.dto.Program;
import com.example.kursed.student.dto.Study;

public interface StudentService {
    /** Формирует отчёт по договорам студента с суммами и последним оплаченным периодом. */
    PaymentReport getPaymentReport(String studentId, String studentNumber);

    /** Проверяет доступ и получает учебные сведения студента. */
    Study getStudyInfo(String studentId, String studentNumber);

    /** Формирует HTML-справку на основе ФИО и данных об обучении студента. */
    Certificate getCertificate(String studentId, String studentNumber);

    /** Проверяет доступ и находит образовательную программу студента. */
    Program getProgram(String studentId);
}
