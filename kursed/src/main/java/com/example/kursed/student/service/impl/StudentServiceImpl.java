package com.example.kursed.student.service.impl;

import com.example.kursed.common.Input;
import com.example.kursed.payment.dto.Balance;
import com.example.kursed.payment.service.PaymentService;
import com.example.kursed.student.dto.Certificate;
import com.example.kursed.student.dto.PaymentReport;
import com.example.kursed.student.dto.Program;
import com.example.kursed.student.dto.Student;
import com.example.kursed.student.dto.Study;
import com.example.kursed.student.dto.StudyDetails;
import com.example.kursed.student.repository.StudentRepository;
import com.example.kursed.student.service.StudentLookup;
import com.example.kursed.student.service.StudentService;
import com.example.kursed.student.service.StudyCertificateRenderer;
import com.example.kursed.utils.dto.FileResponseDto;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class StudentServiceImpl implements StudentService {
    private static final String PAYMENT_REPORT_FORMAT = "Оплачено: %s руб. Остаток к оплате: %s руб. Просрочено: %s.";
    private static final String PAYMENT_SCHEDULE_UNKNOWN = "график платежей не определён";
    private static final String RUBLE_SUFFIX = " руб.";
    private static final String INCOMPLETE_CERTIFICATE_DATA = "Для справки нужны ФИО и сведения об обучении студента";
    private static final String CERTIFICATE_FILENAME = "study-certificate.html";
    private static final String CERTIFICATE_CONTENT_TYPE = "text/html; charset=UTF-8";
    private static final String PROGRAM_NOT_FOUND = "Образовательная программа не найдена";
    private static final String STUDENT_NOT_FOUND = "Студент не найден";
    private final StudentLookup studentLookup;
    private final StudentRepository students;
    private final PaymentService payments;
    private final StudyCertificateRenderer certificates;

    @Override
    public PaymentReport getPaymentReport(String studentId, String studentNumber) {
        Student student = studentLookup.resolve(studentId, studentNumber);
        StudyDetails details = details(student);
        Balance balance = payments.getBalances(List.of(student.id())).getOrDefault(student.id(), Balance.EMPTY);
        String paidMonth = balance.lastPaidMonth() == null ? null : balance.lastPaidMonth().toString();
        String summary = PAYMENT_REPORT_FORMAT.formatted(
            balance.paid().toPlainString(), balance.remaining().toPlainString(),
            balance.debt() == null ? PAYMENT_SCHEDULE_UNKNOWN : balance.debt().toPlainString() + RUBLE_SUFFIX);
        return new PaymentReport(HttpStatus.OK.value(), summary, details.fullName(), balance.paid(), balance.remaining(),
            paidMonth, balance.debt());
    }

    @Override
    public Study getStudyInfo(String studentId, String studentNumber) {
        return details(studentLookup.resolve(studentId, studentNumber)).study();
    }

    @Override
    public Certificate getCertificate(String studentId, String studentNumber) {
        Student student = studentLookup.resolve(studentId, studentNumber);
        StudyDetails details = details(student);
        Program program = students.findProgram(student.id()).orElse(null);
        if (details.fullName() == null || (details.study().group() == null && program == null)) {
            throw Input.conflict(INCOMPLETE_CERTIFICATE_DATA);
        }
        byte[] content = certificates.render(details, program, student.recordBookNumber());
        return new Certificate(new FileResponseDto(CERTIFICATE_FILENAME, CERTIFICATE_CONTENT_TYPE,
            content.length, content));
    }

    @Override
    public Program getProgram(String studentId) {
        Student student = studentLookup.resolve(studentId, null);
        return students.findProgram(student.id()).orElseThrow(() -> Input.missing(PROGRAM_NOT_FOUND));
    }

    private StudyDetails details(Student student) {
        return students.findStudyDetails(student.id()).orElseThrow(() -> Input.missing(STUDENT_NOT_FOUND));
    }

}
