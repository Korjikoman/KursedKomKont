package com.example.kursed.student.controller.impl;

import com.example.kursed.student.controller.StudentController;
import com.example.kursed.student.dto.Certificate;
import com.example.kursed.student.dto.PaymentReport;
import com.example.kursed.student.dto.Program;
import com.example.kursed.student.dto.Selector;
import com.example.kursed.student.dto.Study;
import com.example.kursed.student.service.StudentService;
import com.example.kursed.student.service.StudentLookup;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class StudentControllerImpl implements StudentController {
    private final StudentService students;
    private final StudentLookup studentLookup;

    @Override
    public PaymentReport getPaymentReport(String studentNumber, Selector body) {
        return students.getPaymentReport(currentStudentId(), null);
    }

    @Override
    public Study getStudyInfo(String studentNumber, Selector body) {
        return students.getStudyInfo(currentStudentId(), null);
    }

    @Override
    public Certificate getCertificate(String studentNumber, Selector body) {
        return students.getCertificate(currentStudentId(), null);
    }

    @Override
    public Program getProgram() {
        return students.getProgram(currentStudentId());
    }

    private String currentStudentId() {
        return studentLookup.findCurrentId().toString();
    }
}
