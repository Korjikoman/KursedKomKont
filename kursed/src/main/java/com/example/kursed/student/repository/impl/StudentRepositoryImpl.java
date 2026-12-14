package com.example.kursed.student.repository.impl;

import com.example.kursed.student.dto.Program;
import com.example.kursed.student.dto.Student;
import com.example.kursed.student.dto.Study;
import com.example.kursed.student.dto.StudyDetails;
import com.example.kursed.student.repository.StudentRepository;
import com.example.kursed.student.repository.CurrentStudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class StudentRepositoryImpl implements StudentRepository, CurrentStudentRepository {
    private final JdbcTemplate jdbc;

    private static final String SELECT_STUDENT_BY_ID = """
        SELECT student_id, account_id, record_book_number FROM public.student WHERE student_id = ?
        """;

    private static final String SELECT_STUDENT_BY_ACCOUNT_ID = """
        SELECT student_id FROM public.student WHERE account_id = ?
        """;

    private static final String SELECT_STUDENTS_BY_RECORD_BOOK_NUMBER = """
        SELECT student_id, account_id, record_book_number FROM public.student WHERE record_book_number = ? LIMIT 2
        """;

    private static final String SELECT_STUDY_DETAILS_BY_STUDENT_ID = """
        SELECT study.full_name, coalesce(f.faculty_name, study.faculty_name) AS faculty_name,
               coalesce(p.direction_code, study.direction_code) AS direction_code, study.group_name, study.rating
        FROM public.kk_student_study_info(?) study
        LEFT JOIN public.student_enrollment e ON e.student_id = study.student_id
        LEFT JOIN public.educational_program p USING (educational_program_id)
        LEFT JOIN public.specialty sp ON sp.specialty_id = p.specialty_id
        LEFT JOIN public.faculty f ON f.faculty_id = sp.faculty_id
        """;

    private static final String SELECT_PROGRAM_BY_STUDENT_ID = """
        WITH admitted AS (
            SELECT p.specialty_id, p.program_name, p.study_duration, p.study_form
            FROM public.student_enrollment e JOIN public.educational_program p USING (educational_program_id)
            WHERE e.student_id = ?
        )
        SELECT * FROM admitted
        UNION ALL
        SELECT * FROM public.kk_student_program(?) WHERE NOT EXISTS (SELECT 1 FROM admitted)
        """;

    private static final String COLUMN_STUDENT_ID = "student_id";
    private static final String COLUMN_ACCOUNT_ID = "account_id";
    private static final String COLUMN_RECORD_BOOK_NUMBER = "record_book_number";
    private static final String COLUMN_FULL_NAME = "full_name";
    private static final String COLUMN_FACULTY_NAME = "faculty_name";
    private static final String COLUMN_DIRECTION_CODE = "direction_code";
    private static final String COLUMN_GROUP_NAME = "group_name";
    private static final String COLUMN_RATING = "rating";
    private static final String COLUMN_SPECIALTY_ID = "specialty_id";
    private static final String COLUMN_PROGRAM_NAME = "program_name";
    private static final String COLUMN_STUDY_DURATION = "study_duration";
    private static final String COLUMN_STUDY_FORM = "study_form";

    private static final RowMapper<Student> STUDENT = (rs, row) ->
        new Student(rs.getObject(COLUMN_STUDENT_ID, UUID.class), rs.getObject(COLUMN_ACCOUNT_ID, UUID.class),
            rs.getString(COLUMN_RECORD_BOOK_NUMBER));

    @Override
    public Optional<Student> findById(UUID studentId) {
        return jdbc.query(SELECT_STUDENT_BY_ID, STUDENT, studentId).stream().findFirst();
    }

    @Override
    public Optional<UUID> findStudentIdByAccountId(UUID accountId) {
        return jdbc.queryForList(SELECT_STUDENT_BY_ACCOUNT_ID, UUID.class, accountId).stream().findFirst();
    }

    @Override
    public List<Student> findByRecordBookNumber(String number) {
        return jdbc.query(SELECT_STUDENTS_BY_RECORD_BOOK_NUMBER, STUDENT, number);
    }

    @Override
    public Optional<StudyDetails> findStudyDetails(UUID studentId) {
        return jdbc.query(SELECT_STUDY_DETAILS_BY_STUDENT_ID, (rs, row) -> new StudyDetails(
            rs.getString(COLUMN_FULL_NAME), new Study(rs.getString(COLUMN_FACULTY_NAME), rs.getString(COLUMN_DIRECTION_CODE),
            rs.getString(COLUMN_GROUP_NAME), rs.getBigDecimal(COLUMN_RATING))), studentId).stream().findFirst();
    }

    @Override
    public Optional<Program> findProgram(UUID studentId) {
        return jdbc.query(SELECT_PROGRAM_BY_STUDENT_ID, (rs, row) ->
            new Program(rs.getObject(COLUMN_SPECIALTY_ID, UUID.class), rs.getString(COLUMN_PROGRAM_NAME),
                rs.getInt(COLUMN_STUDY_DURATION), rs.getString(COLUMN_STUDY_FORM)), studentId, studentId).stream().findFirst();
    }
}
