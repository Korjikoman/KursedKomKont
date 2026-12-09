package com.example.kursed.accountant.repository.impl;

import com.example.kursed.accountant.dto.Contract;
import com.example.kursed.accountant.dto.StudentRow;
import com.example.kursed.accountant.repository.AccountantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class AccountantRepositoryImpl implements AccountantRepository {
    private final JdbcTemplate jdbc;

    private static final String SELECT_PAYMENT_CONTRACT_BY_STUDENT_ID_AND_DIRECTION = """
        SELECT * FROM public.kk_student_payment_contract(?, ?)
        """;

    private static final String SELECT_STUDENTS_BY_SPECIALITY = """
        SELECT * FROM public.kk_student_list(?)
        """;

    private static final String COLUMN_GIVEN_NAME = "given_name";
    private static final String COLUMN_SURNAME = "surname";
    private static final String COLUMN_PATRONYMIC = "patronymic";
    private static final String COLUMN_DURATION_DAYS = "duration_days";
    private static final String COLUMN_TOTAL_COST = "total_cost";
    private static final String COLUMN_DIRECTION_CODE = "direction_code";
    private static final String COLUMN_STUDENT_ID = "student_id";
    private static final String COLUMN_RATING = "rating";
    private static final String COLUMN_GROUP_NAME = "group_name";
    private static final String COLUMN_TOTAL_SCORE = "total_score";
    private static final String COLUMN_PAID_THIS_YEAR = "paid_this_year";

    @Override
    public Optional<Contract> findContract(UUID studentId, String directionCode) {
        return jdbc.query(SELECT_PAYMENT_CONTRACT_BY_STUDENT_ID_AND_DIRECTION, (rs, row) ->
            new Contract(rs.getString(COLUMN_GIVEN_NAME), rs.getString(COLUMN_SURNAME), rs.getString(COLUMN_PATRONYMIC),
                rs.getInt(COLUMN_DURATION_DAYS), rs.getBigDecimal(COLUMN_TOTAL_COST), rs.getString(COLUMN_DIRECTION_CODE)),
            studentId, directionCode).stream().findFirst();
    }

    @Override
    public List<StudentRow> listStudents(String specialityCode) {
        return jdbc.query(SELECT_STUDENTS_BY_SPECIALITY, (rs, row) ->
            new StudentRow(rs.getObject(COLUMN_STUDENT_ID, UUID.class), rs.getString(COLUMN_GIVEN_NAME), rs.getString(COLUMN_SURNAME),
                rs.getString(COLUMN_PATRONYMIC), rs.getBigDecimal(COLUMN_RATING), rs.getString(COLUMN_DIRECTION_CODE),
                rs.getString(COLUMN_GROUP_NAME), rs.getLong(COLUMN_TOTAL_SCORE), rs.getBigDecimal(COLUMN_PAID_THIS_YEAR)), specialityCode);
    }
}
