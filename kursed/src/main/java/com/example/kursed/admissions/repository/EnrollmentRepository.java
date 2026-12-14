package com.example.kursed.admissions.repository;

import com.example.kursed.admissions.dto.EnrollmentGroup;
import com.example.kursed.admissions.dto.EnrollmentResult;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class EnrollmentRepository {
    private static final String APPLICANT_ACCOUNTS_FOR_UPDATE = """
        SELECT a.account_id FROM public.user_account a
        JOIN public.user_role r USING (account_id)
        WHERE a.applicant_id = ? AND r.role_name = 'APPLICANT'
        ORDER BY a.account_id
        LIMIT 2
        FOR UPDATE OF a
        """;
    private static final String STUDENTS_BY_APPLICANT = """
        SELECT student_id FROM public.student WHERE applicant_id = ?
        """;
    private static final String ENROLL = """
        INSERT INTO public.student (applicant_id, account_id, record_book_number, enrollment_date)
        VALUES (?, ?, nextval('public.student_record_book_number_seq')::text, CURRENT_DATE)
        ON CONFLICT (record_book_number) DO NOTHING
        RETURNING student_id, record_book_number
        """;
    private static final String COLUMN_STUDENT_ID = "student_id";
    private static final String COLUMN_RECORD_BOOK = "record_book_number";
    private static final String ASSIGN_STUDENT_ROLE = """
        INSERT INTO public.user_role (account_id, role_name, permission)
        VALUES (?, 'STUDENT', 'READ_WRITE')
        ON CONFLICT (account_id, role_name) DO NOTHING
        """;
    private static final String RECORD_ENROLLMENT = """
        INSERT INTO public.student_enrollment (student_id, application_id, educational_program_id)
        VALUES (?, ?, ?)
        """;
    private static final String ASSIGN_STUDY_GROUP = """
        INSERT INTO public.student_study_group (student_id, study_group_id) VALUES (?, ?)
        """;
    private static final String COMPLETE_APPLICATION = """
        UPDATE public.application SET application_status = 'COMPLETED' WHERE application_id = ?
        """;
    private static final String STUDENT_ACCOUNT_FOR_UPDATE = """
        SELECT account_id FROM public.student WHERE student_id = ? FOR UPDATE
        """;
    private static final String REMOVE_STUDENT_ROLE = """
        DELETE FROM public.user_role WHERE account_id = ? AND role_name = 'STUDENT'
        """;
    private static final String HAS_APPLICANT_HISTORY = """
        SELECT EXISTS (SELECT 1 FROM public.application WHERE applicant_id = ? AND application_status <> 'PROCESSED')
            OR EXISTS (SELECT 1 FROM public.student s
                LEFT JOIN public.user_account a ON a.account_id = s.account_id
                WHERE s.applicant_id = ? OR a.applicant_id = ?)
        """;
    private static final String DELETE_APPLICANT_ROLES = """
        DELETE FROM public.user_role r USING public.user_account a
        WHERE r.account_id = a.account_id AND a.applicant_id = ? AND r.role_name = 'APPLICANT'
        """;
    private static final String DELETE_UNUSED_ACCOUNTS = """
        DELETE FROM public.user_account a WHERE a.applicant_id = ?
        AND NOT EXISTS (SELECT 1 FROM public.user_role r WHERE r.account_id = a.account_id)
        """;
    private static final String UNLINK_OTHER_ACCOUNTS = """
        UPDATE public.user_account SET applicant_id = NULL WHERE applicant_id = ?
        """;
    private static final String DELETE_DOCUMENTS = "DELETE FROM public.applicant_document WHERE applicant_id = ?";
    private static final String DELETE_CERTIFICATE = "DELETE FROM public.certificate WHERE applicant_id = ?";
    private static final String DELETE_EXAMS = "DELETE FROM public.exam_result WHERE applicant_id = ?";
    private static final String DELETE_OPEN_APPLICATIONS = """
        DELETE FROM public.application WHERE applicant_id = ? AND application_status = 'PROCESSED'
        """;
    private static final String DELETE_PASSPORTS = """
        DELETE FROM public.passport p USING public.personal_data pd
        WHERE p.personal_data_id = pd.personal_data_id AND pd.applicant_id = ?
        """;
    private static final String DELETE_PERSONAL_DATA = "DELETE FROM public.personal_data WHERE applicant_id = ?";
    private static final String DELETE_APPLICANT = "DELETE FROM public.applicant WHERE applicant_id = ?";

    private final JdbcTemplate jdbc;

    public List<UUID> lockApplicantAccounts(UUID applicantId) {
        return jdbc.queryForList(APPLICANT_ACCOUNTS_FOR_UPDATE, UUID.class, applicantId);
    }

    public boolean hasStudent(UUID applicantId) {
        return !jdbc.queryForList(STUDENTS_BY_APPLICANT, UUID.class, applicantId).isEmpty();
    }

    public EnrollmentResult enroll(UUID applicantId, UUID accountId, UUID applicationId, EnrollmentGroup group) {
        List<EnrollmentResult> enrolled;
        // Если номер уже был выдан до появления последовательности, берём следующий.
        do {
            enrolled = jdbc.query(ENROLL, (rs, row) -> new EnrollmentResult(
                rs.getObject(COLUMN_STUDENT_ID, UUID.class), rs.getString(COLUMN_RECORD_BOOK), group.groupName()),
                applicantId, accountId);
        } while (enrolled.isEmpty());
        EnrollmentResult result = enrolled.getFirst();
        jdbc.update(RECORD_ENROLLMENT, result.studentId(), applicationId, group.programId());
        jdbc.update(ASSIGN_STUDY_GROUP, result.studentId(), group.groupId());
        jdbc.update(COMPLETE_APPLICATION, applicationId);
        jdbc.update(ASSIGN_STUDENT_ROLE, accountId);
        return result;
    }

    public Optional<UUID> lockStudentAccount(UUID studentId) {
        return jdbc.queryForList(STUDENT_ACCOUNT_FOR_UPDATE, UUID.class, studentId).stream().findFirst();
    }

    public boolean removeStudentRole(UUID accountId) {
        return jdbc.update(REMOVE_STUDENT_ROLE, accountId) > 0;
    }

    public boolean hasApplicantHistory(UUID applicantId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(HAS_APPLICANT_HISTORY, Boolean.class,
            applicantId, applicantId, applicantId));
    }

    public void deleteApplicant(UUID applicantId) {
        jdbc.update(DELETE_APPLICANT_ROLES, applicantId);
        jdbc.update(DELETE_UNUSED_ACCOUNTS, applicantId);
        jdbc.update(UNLINK_OTHER_ACCOUNTS, applicantId);
        jdbc.update(DELETE_DOCUMENTS, applicantId);
        jdbc.update(DELETE_CERTIFICATE, applicantId);
        jdbc.update(DELETE_EXAMS, applicantId);
        jdbc.update(DELETE_OPEN_APPLICATIONS, applicantId);
        jdbc.update(DELETE_PASSPORTS, applicantId);
        jdbc.update(DELETE_PERSONAL_DATA, applicantId);
        jdbc.update(DELETE_APPLICANT, applicantId);
    }
}
