package com.example.kursed.student.controller.impl;

import com.example.kursed.common.Input;
import com.example.kursed.student.controller.StudentController;
import com.example.kursed.student.dto.Certificate;
import com.example.kursed.student.dto.PaymentReport;
import com.example.kursed.student.dto.Program;
import com.example.kursed.student.dto.Selector;
import com.example.kursed.student.dto.Study;
import com.example.kursed.student.service.StudentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class StudentControllerImpl implements StudentController {
    private final StudentService students;

    @Override
    public PaymentReport getPaymentReport(String studentId, String studentNumber, Selector body) {
        return students.getPaymentReport(studentId, number(studentNumber, body));
    }

    @Override
    public Study getStudyInfo(String studentId, String studentNumber, Selector body) {
        return students.getStudyInfo(studentId, number(studentNumber, body));
    }

    @Override
    public Certificate getCertificate(String studentId, String studentNumber, Selector body) {
        return students.getCertificate(studentId, number(studentNumber, body));
    }

    @Override
    public Program getProgram(String studentId) {
        return students.getProgram(studentId);
    }

    private String number(String query, Selector body) {
        return Input.orElse(query, body == null ? null : body.studentNumber());
    }
}
