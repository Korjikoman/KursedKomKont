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
import com.example.kursed.utils.dto.FileResponseDto;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.HtmlUtils;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class StudentServiceImpl implements StudentService {
    private static final String PAYMENT_REPORT_FORMAT = "Оплачено: %s руб. Остаток к оплате: %s руб. Просрочено: %s.";
    private static final String PAYMENT_SCHEDULE_UNKNOWN = "график платежей не определён";
    private static final String RUBLE_SUFFIX = " руб.";
    private static final String INCOMPLETE_CERTIFICATE_DATA = "Для справки нужны ФИО и учебная группа студента";
    private static final String CERTIFICATE_FILENAME = "study-certificate.html";
    private static final String CERTIFICATE_CONTENT_TYPE = "text/html; charset=UTF-8";
    private static final String PROGRAM_NOT_FOUND = "Образовательная программа не найдена";
    private static final String STUDENT_NOT_FOUND = "Студент не найден";
    private static final String MISSING_CERTIFICATE_VALUE = "—";
    private static final String CERTIFICATE_TEMPLATE = """
        <!doctype html>
        <html lang="ru"><head><meta charset="utf-8"><title>Справка об обучении</title></head>
        <body><main>
        <h1>Справка об обучении</h1>
        <p>Подтверждается, что %s числится в учебной группе %s.</p>
        <p>Факультет: %s<br>Направление: %s<br>Студенческий билет: %s</p>
        <p>Дата формирования: %s</p>
        </main></body></html>
        """;

    private final StudentLookup studentLookup;
    private final StudentRepository students;
    private final PaymentService payments;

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
        if (details.fullName() == null || details.study().group() == null) {
            throw Input.conflict(INCOMPLETE_CERTIFICATE_DATA);
        }
        String html = CERTIFICATE_TEMPLATE.formatted(
            escape(details.fullName()), escape(details.study().group()), escape(details.study().faculty()),
            escape(details.study().directionCode()), escape(student.recordBookNumber()), LocalDate.now());
        byte[] content = html.getBytes(StandardCharsets.UTF_8);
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

    private String escape(String text) {
        return HtmlUtils.htmlEscape(text == null ? MISSING_CERTIFICATE_VALUE : text, StandardCharsets.UTF_8.name());
    }
}
