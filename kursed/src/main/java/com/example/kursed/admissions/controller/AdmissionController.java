package com.example.kursed.admissions.controller;

import com.example.kursed.admissions.dto.AdmissionPriority;
import com.example.kursed.admissions.dto.AdmissionProgram;
import com.example.kursed.admissions.dto.ApplicantSearch;
import com.example.kursed.admissions.dto.ApplicantSearchResult;
import com.example.kursed.admissions.dto.EnrolledStudent;
import com.example.kursed.admissions.dto.EnrollmentGroup;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;
import java.util.UUID;

@Tag(name = "Приёмная комиссия")
@RequestMapping("/admissions")
public interface AdmissionController {
    @Operation(summary = "Получить каталог направлений для заявления")
    @GetMapping("/programs")
    List<AdmissionProgram> getPrograms();

    @Operation(summary = "Получить список предметов для ввода экзаменационных баллов")
    @GetMapping("/exam-subjects")
    List<String> getExamSubjects();

    @Operation(summary = "Получить список действующих студентов")
    @GetMapping("/students")
    List<EnrolledStudent> getStudents();

    @Operation(summary = "Получить направления анкеты по приоритету")
    @GetMapping("/applicants/{applicantId}/priorities")
    List<AdmissionPriority> getPriorities(@PathVariable UUID applicantId);

    @Operation(summary = "Получить учебные группы для программ из открытого заявления")
    @GetMapping("/applicants/{applicantId}/enrollment-groups")
    List<EnrollmentGroup> getEnrollmentGroups(@PathVariable UUID applicantId);

    @Operation(summary = "Найти абитуриентов по ФИО, паспорту, СНИЛС или направлению")
    @PostMapping("/applicants/search")
    ApplicantSearchResult search(@RequestBody ApplicantSearch request);
}
