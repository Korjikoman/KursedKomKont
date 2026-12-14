package com.example.kursed.accountant.controller.impl;

import com.example.kursed.accountant.controller.AccountantController;
import com.example.kursed.accountant.dto.*;
import com.example.kursed.student.dto.StudentRow;
import com.example.kursed.accountant.service.AccountantService;
import com.example.kursed.common.Input;
import com.example.kursed.student.dto.StudentsDto;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class AccountantControllerImpl implements AccountantController {
    private final AccountantService accountant;

    @Override
    public Contract getContract(String studentId, String studentNumber, String directionCode, ContractSelector body) {
        return accountant.getContract(studentId, Input.orElse(studentNumber, body == null ? null : body.studentNumber()),
            Input.orElse(directionCode, body == null ? null : body.directionCode()));
    }

    @Override
    public SignedContract signContract(UUID studentId, ContractPaymentTerms request) {
        return accountant.signContract(studentId, request.paymentPeriodicity());
    }

    @Override
    public StudentsDto getStudents(SpecialtySelector specialityCode) {
        List<StudentRow> studentsList;
        if (Objects.isNull(specialityCode)) {
            studentsList = accountant.getStudents(null);
        } else {
            studentsList = accountant.getStudents(specialityCode.specialityCode());
        }
        return new StudentsDto(studentsList);
    }

    @Override
    public StudentsDto getStudentsByContract(boolean hasContract, SpecialtySelector specialityCode) {
        return new StudentsDto(accountant.getStudentsByContract(
            specialityCode == null ? null : specialityCode.specialityCode(), hasContract));
    }


    @Override
    public DebtorsDto getDebtors(SpecialtySelector specialityCode) {
        List<Debtor> debtors;
        if (Objects.isNull(specialityCode)) {
            debtors = accountant.getDebtors(null);
        }
        else {
            debtors = accountant.getDebtors(specialityCode.specialityCode());
        }
        return new DebtorsDto(debtors);
    }

    @Override
    public IncomeFinanceDto getIncomeByPeriod(PeriodDto period) {
        return null;
    }
}
