package com.example.kursed.accountant.controller.impl;

import com.example.kursed.accountant.controller.AccountantController;
import com.example.kursed.accountant.dto.Contract;
import com.example.kursed.accountant.dto.ContractSelector;
import com.example.kursed.accountant.dto.Debtor;
import com.example.kursed.accountant.dto.SpecialtySelector;
import com.example.kursed.accountant.dto.StudentRow;
import com.example.kursed.accountant.service.AccountantService;
import com.example.kursed.common.Input;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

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
    public List<StudentRow> getStudents(String specialityCode, SpecialtySelector body) {
        return accountant.getStudents(Input.orElse(specialityCode, body == null ? null : body.specialityCode()));
    }

    @Override
    public List<Debtor> getDebtors(String specialityCode, SpecialtySelector body) {
        return accountant.getDebtors(Input.orElse(specialityCode, body == null ? null : body.specialityCode()));
    }
}
