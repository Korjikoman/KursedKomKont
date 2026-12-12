package com.example.kursed.student.service;

import com.example.kursed.common.Input;
import com.example.kursed.security.Access;
import com.example.kursed.student.dto.Student;
import com.example.kursed.student.repository.CurrentStudentRepository;
import com.example.kursed.student.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class StudentLookup {
    private static final int MAX_STUDENT_IDENTIFIER_LENGTH = 50;
    private static final int MAX_UNAMBIGUOUS_MATCHES = 1;
    private static final String STUDENT_ID_FIELD = "studentId";
    private static final String STUDENT_NOT_FOUND = "Студент не найден";
    private static final String STUDENT_NUMBER_MISMATCH = "studentNumber не совпадает с указанным студентом";
    private static final String AMBIGUOUS_STUDENT_NUMBER = "Номер студенческого неоднозначен, используйте UUID";

    private final StudentRepository students;
    private final CurrentStudentRepository studentAccounts;

    public UUID findCurrentId() {
        return studentAccounts.findStudentIdByAccountId(Access.currentAccount().accountId())
            .orElseThrow(() -> Input.missing(STUDENT_NOT_FOUND));
    }

    public Student resolve(String studentId, String recordBookNumber) {
        String id = Input.required(studentId, MAX_STUDENT_IDENTIFIER_LENGTH, STUDENT_ID_FIELD);
        UUID uuid = Input.uuidOrNull(id);
        Student student = (uuid == null ? findByNumber(id) : students.findById(uuid))
            .orElseThrow(() -> Input.missing(STUDENT_NOT_FOUND));
        Access.requireStudentOwnerOrEmployee(student.accountId());
        if (recordBookNumber != null && !student.recordBookNumber().equals(recordBookNumber.strip())
                && !student.id().toString().equalsIgnoreCase(recordBookNumber.strip())) {
            throw Input.invalid(STUDENT_NUMBER_MISMATCH);
        }
        return student;
    }

    private Optional<Student> findByNumber(String number) {
        List<Student> matches = students.findByRecordBookNumber(number);
        if (matches.size() > MAX_UNAMBIGUOUS_MATCHES) {
            throw Input.conflict(AMBIGUOUS_STUDENT_NUMBER);
        }
        return matches.stream().findFirst();
    }
}
