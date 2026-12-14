package com.example.kursed.accountant.service.impl;

import com.example.kursed.accountant.dto.Contract;
import com.example.kursed.accountant.dto.Debtor;
import com.example.kursed.accountant.dto.SignedContract;
import com.example.kursed.student.dto.StudentRow;
import com.example.kursed.accountant.repository.AccountantRepository;
import com.example.kursed.accountant.service.AccountantService;
import com.example.kursed.common.Input;
import com.example.kursed.payment.dto.Balance;
import com.example.kursed.payment.dto.PaymentPeriodicity;
import com.example.kursed.payment.service.PaymentService;
import com.example.kursed.student.dto.Student;
import com.example.kursed.student.service.StudentLookup;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class AccountantServiceImpl implements AccountantService {
    private static final int MAX_DIRECTION_CODE_LENGTH = 50;
    private static final int MAX_SPECIALTY_CODE_LENGTH = 50;
    private static final String DIRECTION_CODE_FIELD = "directionCode";
    private static final String SPECIALITY_CODE_FIELD = "specialityCode";
    private static final String CONTRACT_NOT_FOUND = "Договор не найден";
    private static final String STUDENT_NOT_FOUND = "Действующий студент не найден";
    private static final String CONTRACT_ALREADY_SIGNED = "У студента уже есть договор";
    private static final String CONTRACT_TEMPLATE_NOT_FOUND = "Для программы студента и его набора нет образца договора";
    private static final String PAYMENT_PERIODICITY_REQUIRED = "Выберите периодичность оплаты";

    private final AccountantRepository reports;
    private final StudentLookup studentLookup;
    private final PaymentService payments;

    @Override
    public Contract getContract(String studentId, String studentNumber, String directionCode) {
        Student student = studentLookup.resolve(studentId, studentNumber);
        String code = Input.text(directionCode, MAX_DIRECTION_CODE_LENGTH, DIRECTION_CODE_FIELD);
        return reports.findContract(student.id(), code).orElseThrow(() -> Input.missing(CONTRACT_NOT_FOUND));
    }

    @Override
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public SignedContract signContract(UUID studentId, PaymentPeriodicity paymentPeriodicity) {
        if (paymentPeriodicity == null) {
            throw Input.invalid(PAYMENT_PERIODICITY_REQUIRED);
        }
        if (!reports.lockActiveStudent(studentId)) {
            throw Input.missing(STUDENT_NOT_FOUND);
        }
        if (reports.hasContract(studentId)) {
            throw Input.conflict(CONTRACT_ALREADY_SIGNED);
        }
        try {
            return reports.insertContract(studentId, paymentPeriodicity)
                .orElseThrow(() -> Input.conflict(CONTRACT_TEMPLATE_NOT_FOUND));
        } catch (DuplicateKeyException ignored) {
            throw Input.conflict(CONTRACT_ALREADY_SIGNED);
        }
    }

    @Override
    public List<StudentRow> getStudents(String specialityCode) {
        return reports.listActiveStudents(normalizeSpecialty(specialityCode), null);
    }

    @Override
    public List<StudentRow> getStudentsByContract(String specialityCode, boolean hasContract) {
        return reports.listActiveStudents(normalizeSpecialty(specialityCode), hasContract);
    }

    @Override
    public List<Debtor> getDebtors(String specialityCode) {
        List<StudentRow> students = getStudents(specialityCode);
        Map<UUID, Balance> balances = payments.getBalances(students.stream().map(StudentRow::studentId).toList());
        List<Debtor> debtors = new ArrayList<>();
        for (StudentRow student : students) {
            Balance balance = balances.getOrDefault(student.studentId(), Balance.EMPTY);
            if (balance.remaining().signum() > 0) {
                debtors.add(new Debtor(student.studentName(), student.studentSurname(), student.studentPatronymic(),
                    balance.debt(), balance.remaining(), balance.paymentPeriodicity(), student.directionCode(), student.group()));
            }
        }
        debtors.sort(Comparator.comparing(Debtor::debt, Comparator.nullsLast(Comparator.reverseOrder()))
            .thenComparing(Debtor::remainingToPay, Comparator.reverseOrder()));
        return debtors;
    }

    @Override
    public List<Debtor> getDebtors() {
        return getDebtors(null);
    }

    private String normalizeSpecialty(String raw) {
        return Input.text(raw, MAX_SPECIALTY_CODE_LENGTH, SPECIALITY_CODE_FIELD);
    }
}
