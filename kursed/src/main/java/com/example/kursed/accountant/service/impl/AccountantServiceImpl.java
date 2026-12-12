package com.example.kursed.accountant.service.impl;

import com.example.kursed.accountant.dto.Contract;
import com.example.kursed.accountant.dto.Debtor;
import com.example.kursed.student.dto.StudentRow;
import com.example.kursed.accountant.repository.AccountantRepository;
import com.example.kursed.accountant.service.AccountantService;
import com.example.kursed.common.Input;
import com.example.kursed.payment.dto.Balance;
import com.example.kursed.payment.service.PaymentService;
import com.example.kursed.student.dto.Student;
import com.example.kursed.student.service.StudentLookup;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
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
    public List<StudentRow> getStudents(String specialityCode) {
        return reports.listStudents(normalizeSpecialty(specialityCode));
    }

    @Override
    public List<Debtor> getDebtors(String specialityCode) {
        List<StudentRow> students = getStudents(specialityCode);
        Map<UUID, Balance> balances = payments.getBalances(students.stream().map(StudentRow::studentId).toList());
        List<Debtor> debtors = new ArrayList<>();
        for (StudentRow student : students) {
            BigDecimal debt = balances.getOrDefault(student.studentId(), Balance.EMPTY).debt();
            if (debt != null && debt.signum() > 0) {
                debtors.add(new Debtor(student.studentName(), student.studentSurname(), student.studentPatronymic(),
                    debt, student.directionCode(), student.group()));
            }
        }
        debtors.sort(Comparator.comparing(Debtor::debt).reversed());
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
