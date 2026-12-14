package com.example.kursed.admissions.repository.impl;

import com.example.kursed.admissions.dto.AdmissionPriority;
import com.example.kursed.admissions.dto.AdmissionProgram;
import com.example.kursed.admissions.dto.ApplicantSearch;
import com.example.kursed.admissions.dto.ApplicantSearchRow;
import com.example.kursed.admissions.dto.EnrolledStudent;
import com.example.kursed.admissions.dto.EnrollmentGroup;
import com.example.kursed.admissions.repository.AdmissionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

@Repository
@RequiredArgsConstructor
public class AdmissionRepositoryImpl implements AdmissionRepository {
    private static final String PROGRAMS = """
        SELECT educational_program_id, direction_code, program_name, study_form
        FROM public.educational_program ORDER BY direction_code, program_name, study_form
        """;
    private static final String STUDENTS = """
        SELECT s.student_id, study.full_name, s.record_book_number, s.enrollment_date,
               coalesce(p.direction_code, study.direction_code, previous_specialty.specialty_code) AS direction_code,
               coalesce(p.program_name, previous_program.program_name) AS program_name, study.group_name
        FROM public.student s
        JOIN public.user_role r ON r.account_id = s.account_id AND r.role_name = 'STUDENT'
        CROSS JOIN LATERAL public.kk_student_study_info(s.student_id) study
        LEFT JOIN public.student_enrollment e ON e.student_id = s.student_id
        LEFT JOIN public.educational_program p ON p.educational_program_id = e.educational_program_id
        LEFT JOIN LATERAL public.kk_student_program(s.student_id) previous_program ON e.student_id IS NULL
        LEFT JOIN public.specialty previous_specialty ON previous_specialty.specialty_id = previous_program.specialty_id
        ORDER BY study.surname NULLS LAST, study.given_name, study.patronymic, s.student_id
        """;
    private static final String COUNT_DIRECTIONS = """
        SELECT count(DISTINCT direction_code) FROM public.educational_program
        WHERE educational_program_id IN (:programIds)
        """;
    private static final String LATEST_APPLICATION = """
        SELECT application_id FROM public.application
        WHERE applicant_id = :applicantId AND application_status <> 'CANCELLED'
        ORDER BY submission_date DESC, (application_status = 'PROCESSED') DESC, application_id DESC
        LIMIT 1
        """;
    private static final String OPEN_APPLICATION = """
        SELECT application_id FROM public.application
        WHERE applicant_id = :applicantId AND application_status = 'PROCESSED'
        ORDER BY submission_date DESC, application_id DESC LIMIT 1
        """;
    private static final String CREATE_APPLICATION = """
        INSERT INTO public.application (admission_campaign_id, applicant_id, application_number,
            submission_date, application_status)
        SELECT admission_campaign_id, :applicantId, 'П-' || gen_random_uuid()::text,
               CURRENT_DATE, 'PROCESSED'::public.application_status
        FROM public.admission_campaign
        ORDER BY (CURRENT_DATE BETWEEN start_date AND end_date) DESC, start_date DESC, admission_campaign_id
        LIMIT 1
        RETURNING application_id
        """;
    private static final String DELETE_PRIORITIES = """
        DELETE FROM public.application_educational_program_priority WHERE application_id = :applicationId
        """;
    private static final String INSERT_PRIORITY = """
        INSERT INTO public.application_educational_program_priority (application_id, educational_program_id, priority)
        VALUES (:applicationId, :programId, :priority)
        """;
    private static final String PRIORITIES = """
        SELECT p.educational_program_id, p.direction_code, p.program_name, p.study_form, choice.priority
        FROM public.application_educational_program_priority choice
        JOIN public.educational_program p USING (educational_program_id)
        WHERE choice.application_id = (
        """ + LATEST_APPLICATION + """
        )
        ORDER BY choice.priority, p.educational_program_id
        """;
    private static final String HAS_PRIORITY = """
        SELECT EXISTS (SELECT 1 FROM public.application_educational_program_priority
            WHERE application_id = :applicationId AND educational_program_id = :programId)
        """;
    private static final String ENROLLMENT_GROUPS = """
        SELECT g.study_group_id, g.group_name, p.educational_program_id
        FROM public.application a
        JOIN public.admission_campaign c USING (admission_campaign_id)
        JOIN public.application_educational_program_priority choice USING (application_id)
        JOIN public.educational_program p USING (educational_program_id)
        JOIN public.study_group g ON g.specialty_id = p.specialty_id
            AND g.admission_year = extract(year FROM c.start_date)::integer
        WHERE a.application_id = :applicationId AND a.application_status = 'PROCESSED'
        """;
    private static final String LIST_ENROLLMENT_GROUPS = ENROLLMENT_GROUPS + """
        ORDER BY choice.priority, g.group_name, g.study_group_id
        """;
    private static final String LOCK_ENROLLMENT_GROUP = ENROLLMENT_GROUPS + """
          AND p.educational_program_id = :programId AND g.study_group_id = :groupId
        FOR SHARE OF g, p, c
        """;
    private static final String SEARCH = """
        WITH filters AS (
            SELECT cast(:name AS text) AS name, cast(:surname AS text) AS surname,
                   cast(:patronymic AS text) AS patronymic, cast(:passportSeries AS text) AS series,
                   cast(:passportNumber AS text) AS passport_number, cast(:snils AS text) AS snils,
                   cast(:directionCode AS text) AS direction_code
        )
        SELECT a.applicant_id, i.given_name, i.surname, i.patronymic, i.series, i.passport_number,
               i.snils, s.student_id, s.record_book_number, EXISTS (
                   SELECT 1 FROM public.user_role r WHERE r.account_id = s.account_id AND r.role_name = 'STUDENT'
               ) AS active_student
        FROM public.applicant a
        CROSS JOIN filters f
        CROSS JOIN LATERAL public.kk_applicant_identity(a.applicant_id) i
        LEFT JOIN LATERAL (
            SELECT s.student_id, s.account_id, s.record_book_number
            FROM public.student s JOIN public.user_account u USING (account_id)
            WHERE s.applicant_id = a.applicant_id OR u.applicant_id = a.applicant_id
            ORDER BY s.enrollment_date DESC, s.student_id LIMIT 1
        ) s ON true
        WHERE (f.name IS NULL OR starts_with(lower(i.given_name COLLATE "pg_c_utf8"), lower(f.name COLLATE "pg_c_utf8")))
          AND (f.surname IS NULL OR starts_with(lower(i.surname COLLATE "pg_c_utf8"), lower(f.surname COLLATE "pg_c_utf8")))
          AND (f.patronymic IS NULL OR starts_with(lower(i.patronymic COLLATE "pg_c_utf8"), lower(f.patronymic COLLATE "pg_c_utf8")))
          AND (f.series IS NULL OR i.series = f.series)
          AND (f.passport_number IS NULL OR i.passport_number = f.passport_number)
          AND (f.snils IS NULL OR regexp_replace(i.snils, '[^0-9]', '', 'g') = f.snils)
          AND (f.direction_code IS NULL OR (s.student_id IS NULL AND EXISTS (
              SELECT 1 FROM public.application app
              JOIN public.application_educational_program_priority choice USING (application_id)
              JOIN public.educational_program program USING (educational_program_id)
              WHERE app.applicant_id = a.applicant_id AND app.application_status = 'PROCESSED'
                AND program.direction_code = f.direction_code
          )))
        ORDER BY i.surname, i.given_name, i.patronymic, a.applicant_id
        LIMIT :limit
        """;
    private static final String APPLICATION_ID = "applicationId";
    private static final String APPLICANT_ID = "applicantId";
    private static final String PROGRAM_ID = "programId";
    private static final String GROUP_ID = "groupId";
    private static final String COLUMN_PROGRAM_ID = "educational_program_id";
    private static final String COLUMN_DIRECTION = "direction_code";
    private static final String COLUMN_PROGRAM_NAME = "program_name";
    private static final String COLUMN_STUDY_FORM = "study_form";
    private static final String COLUMN_PRIORITY = "priority";
    private static final String COLUMN_APPLICANT_ID = "applicant_id";
    private static final String COLUMN_GIVEN_NAME = "given_name";
    private static final String COLUMN_SURNAME = "surname";
    private static final String COLUMN_PATRONYMIC = "patronymic";
    private static final String COLUMN_SERIES = "series";
    private static final String COLUMN_PASSPORT_NUMBER = "passport_number";
    private static final String COLUMN_SNILS = "snils";
    private static final String COLUMN_STUDENT_ID = "student_id";
    private static final String COLUMN_RECORD_BOOK = "record_book_number";
    private static final String COLUMN_ACTIVE_STUDENT = "active_student";
    private static final String COLUMN_FULL_NAME = "full_name";
    private static final String COLUMN_GROUP_NAME = "group_name";
    private static final String COLUMN_STUDY_GROUP_ID = "study_group_id";
    private static final String COLUMN_ENROLLMENT_DATE = "enrollment_date";

    private static final RowMapper<EnrollmentGroup> ENROLLMENT_GROUP_ROW = (rs, row) -> new EnrollmentGroup(
        rs.getObject(COLUMN_STUDY_GROUP_ID, UUID.class), rs.getObject(COLUMN_PROGRAM_ID, UUID.class),
        rs.getString(COLUMN_GROUP_NAME));

    private final NamedParameterJdbcTemplate jdbc;

    @Override
    public List<AdmissionProgram> findPrograms() {
        return jdbc.query(PROGRAMS, (rs, row) -> program(rs));
    }

    @Override
    public List<EnrolledStudent> findStudents() {
        return jdbc.query(STUDENTS, (rs, row) -> new EnrolledStudent(
            rs.getObject(COLUMN_STUDENT_ID, UUID.class), rs.getString(COLUMN_FULL_NAME),
            rs.getString(COLUMN_RECORD_BOOK), rs.getString(COLUMN_DIRECTION), rs.getString(COLUMN_PROGRAM_NAME),
            rs.getString(COLUMN_GROUP_NAME), rs.getObject(COLUMN_ENROLLMENT_DATE, LocalDate.class)));
    }

    @Override
    public int countDirections(List<UUID> programIds) {
        return jdbc.queryForObject(COUNT_DIRECTIONS, Map.of("programIds", programIds), Integer.class);
    }

    @Override
    public Optional<UUID> findOpenApplication(UUID applicantId) {
        return jdbc.queryForList(OPEN_APPLICATION, Map.of(APPLICANT_ID, applicantId), UUID.class).stream().findFirst();
    }

    @Override
    public Optional<UUID> createApplication(UUID applicantId) {
        return jdbc.queryForList(CREATE_APPLICATION, Map.of(APPLICANT_ID, applicantId), UUID.class).stream().findFirst();
    }

    @Override
    public void replacePriorities(UUID applicationId, List<UUID> programIds) {
        jdbc.update(DELETE_PRIORITIES, Map.of(APPLICATION_ID, applicationId));
        var choices = IntStream.range(0, programIds.size())
            .mapToObj(index -> new MapSqlParameterSource(APPLICATION_ID, applicationId)
                .addValue(PROGRAM_ID, programIds.get(index)).addValue("priority", index + 1))
            .toArray(MapSqlParameterSource[]::new);
        jdbc.batchUpdate(INSERT_PRIORITY, choices);
    }

    @Override
    public List<AdmissionPriority> findPriorities(UUID applicantId) {
        return jdbc.query(PRIORITIES, Map.of(APPLICANT_ID, applicantId),
            (rs, row) -> new AdmissionPriority(rs.getInt(COLUMN_PRIORITY), program(rs)));
    }

    @Override
    public boolean hasPriority(UUID applicationId, UUID programId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(HAS_PRIORITY,
            Map.of(APPLICATION_ID, applicationId, PROGRAM_ID, programId), Boolean.class));
    }

    @Override
    public List<EnrollmentGroup> findEnrollmentGroups(UUID applicationId) {
        return jdbc.query(LIST_ENROLLMENT_GROUPS, Map.of(APPLICATION_ID, applicationId), ENROLLMENT_GROUP_ROW);
    }

    @Override
    public Optional<EnrollmentGroup> lockEnrollmentGroup(UUID applicationId, UUID programId, UUID groupId) {
        return jdbc.query(LOCK_ENROLLMENT_GROUP,
            Map.of(APPLICATION_ID, applicationId, PROGRAM_ID, programId, GROUP_ID, groupId), ENROLLMENT_GROUP_ROW)
            .stream().findFirst();
    }

    @Override
    public List<ApplicantSearchRow> search(ApplicantSearch filter, int limit) {
        var parameters = new MapSqlParameterSource()
            .addValue("name", filter.name()).addValue("surname", filter.surname())
            .addValue("patronymic", filter.patronymic()).addValue("passportSeries", filter.passportSeries())
            .addValue("passportNumber", filter.passportNumber()).addValue("snils", filter.snilsNumber())
            .addValue("directionCode", filter.directionCode()).addValue("limit", limit);
        return jdbc.query(SEARCH, parameters, (rs, row) -> new ApplicantSearchRow(
            rs.getObject(COLUMN_APPLICANT_ID, UUID.class), rs.getString(COLUMN_GIVEN_NAME), rs.getString(COLUMN_SURNAME),
            rs.getString(COLUMN_PATRONYMIC), rs.getString(COLUMN_SERIES), rs.getString(COLUMN_PASSPORT_NUMBER),
            rs.getString(COLUMN_SNILS), rs.getObject(COLUMN_STUDENT_ID, UUID.class), rs.getString(COLUMN_RECORD_BOOK),
            rs.getBoolean(COLUMN_ACTIVE_STUDENT)));
    }

    private AdmissionProgram program(ResultSet rs) throws SQLException {
        return new AdmissionProgram(rs.getObject(COLUMN_PROGRAM_ID, UUID.class), rs.getString(COLUMN_DIRECTION),
            rs.getString(COLUMN_PROGRAM_NAME), rs.getString(COLUMN_STUDY_FORM));
    }
}
