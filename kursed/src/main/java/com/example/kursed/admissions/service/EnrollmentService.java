package com.example.kursed.admissions.service;

import com.example.kursed.admissions.dto.EnrollmentResult;
import com.example.kursed.admissions.repository.DocumentRepository;
import com.example.kursed.admissions.repository.AdmissionRepository;
import com.example.kursed.admissions.repository.EnrollmentRepository;
import com.example.kursed.common.Input;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EnrollmentService {
    private static final String APPLICANT_ID = "applicantId";
    private static final String STUDENT_ID = "studentId";
    private static final String APPLICANT_NOT_FOUND = "Абитуриент не найден";
    private static final String STUDENT_NOT_FOUND = "Студент не найден";
    private static final String ALREADY_ENROLLED = "У абитуриента уже есть студенческая запись";
    private static final String ONE_ACCOUNT_REQUIRED = "Для зачисления нужен ровно один аккаунт абитуриента";
    private static final String ALREADY_EXPELLED = "У аккаунта уже отсутствует роль студента";
    private static final String APPLICANT_HISTORY = "Нельзя удалить абитуриента с закрытым заявлением или студенческой записью";
    private static final String NO_OPEN_APPLICATION = "Сначала укажите направления в анкете абитуриента";
    private static final String PRIORITY_REQUIRED = "Выберите направление из заявления абитуриента";
    private static final String GROUP_REQUIRED = "Выберите учебную группу";
    private static final String GROUP_UNAVAILABLE = "Группа не подходит для выбранной программы и года приёмной кампании";

    private final DocumentRepository documents;
    private final EnrollmentRepository enrollment;
    private final AdmissionRepository applications;

    @Transactional
    public EnrollmentResult enroll(UUID applicantId, UUID programId, UUID groupId) {
        lockApplicant(applicantId);
        if (enrollment.hasStudent(applicantId)) {
            throw Input.conflict(ALREADY_ENROLLED);
        }
        UUID applicationId = applications.findOpenApplication(applicantId)
            .orElseThrow(() -> Input.conflict(NO_OPEN_APPLICATION));
        if (programId == null || !applications.hasPriority(applicationId, programId)) {
            throw Input.invalid(PRIORITY_REQUIRED);
        }
        if (groupId == null) {
            throw Input.invalid(GROUP_REQUIRED);
        }
        var group = applications.lockEnrollmentGroup(applicationId, programId, groupId)
            .orElseThrow(() -> Input.invalid(GROUP_UNAVAILABLE));
        List<UUID> accounts = enrollment.lockApplicantAccounts(applicantId);
        if (accounts.size() != 1) {
            throw Input.conflict(ONE_ACCOUNT_REQUIRED);
        }
        return enrollment.enroll(applicantId, accounts.getFirst(), applicationId, group);
    }

    @Transactional
    public void expel(String requestedId) {
        UUID studentId = requestedId == null ? null : Input.uuidOrNull(requestedId);
        if (studentId == null) {
            throw Input.invalid(STUDENT_ID);
        }
        UUID accountId = enrollment.lockStudentAccount(studentId).orElseThrow(() -> Input.missing(STUDENT_NOT_FOUND));
        // Сохраняем учебную и финансовую историю, убираем доступ в кабинет студента.
        if (!enrollment.removeStudentRole(accountId)) {
            throw Input.conflict(ALREADY_EXPELLED);
        }
    }

    @Transactional
    public void deleteApplicant(UUID applicantId) {
        lockApplicant(applicantId);
        if (enrollment.hasApplicantHistory(applicantId)) {
            throw Input.conflict(APPLICANT_HISTORY);
        }
        enrollment.deleteApplicant(applicantId);
    }

    private void lockApplicant(UUID applicantId) {
        if (applicantId == null) {
            throw Input.invalid(APPLICANT_ID);
        }
        if (!documents.lockApplicant(applicantId)) {
            throw Input.missing(APPLICANT_NOT_FOUND);
        }
    }
}
