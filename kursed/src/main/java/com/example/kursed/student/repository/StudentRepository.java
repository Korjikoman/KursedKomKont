package com.example.kursed.student.repository;

import com.example.kursed.student.dto.Program;
import com.example.kursed.student.dto.Student;
import com.example.kursed.student.dto.StudyDetails;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface StudentRepository {
    /** Ищет зачисленного студента по UUID. */
    Optional<Student> findById(UUID studentId);

    /** Ищет до двух записей по номеру билета, чтобы обнаружить неоднозначность. */
    List<Student> findByRecordBookNumber(String number);

    /** Читает ФИО и учебные сведения для отчётов и справки. */
    Optional<StudyDetails> findStudyDetails(UUID studentId);

    /** Читает название, срок и форму обучения по программе студента. */
    Optional<Program> findProgram(UUID studentId);
}
