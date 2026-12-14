package com.example.kursed.admissions.service;

import com.example.kursed.admissions.dto.AdmissionPriority;
import com.example.kursed.admissions.dto.AdmissionProgram;
import com.example.kursed.admissions.dto.ApplicantSearch;
import com.example.kursed.admissions.dto.ApplicantSearchResult;
import com.example.kursed.admissions.dto.EnrolledStudent;
import com.example.kursed.admissions.dto.EnrollmentGroup;

import java.util.List;
import java.util.UUID;

public interface AdmissionService {
    /** Возвращает каталог направлений для формы заявления. */
    List<AdmissionProgram> getPrograms();

    /** Возвращает список предметов для формы ввода баллов. */
    List<String> getExamSubjects();

    /** Загружает сведения о действующих студентах. */
    List<EnrolledStudent> getStudents();

    /** Читает сохранённые приоритеты анкеты. */
    List<AdmissionPriority> getPriorities(UUID applicantId);

    /** Возвращает группы по выбранным программам и году приёмной кампании. */
    List<EnrollmentGroup> getEnrollmentGroups(UUID applicantId);

    /** Сохраняет три разных направления; вызывается внутри записи анкеты. */
    void savePriorities(UUID applicantId, List<UUID> programIds);

    /** Ищет анкеты по имени и номерам документов. */
    ApplicantSearchResult search(ApplicantSearch request);
}
