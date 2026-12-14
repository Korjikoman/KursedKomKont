package com.example.kursed.accountant.repository.impl;

import com.example.kursed.accountant.dto.Contract;
import com.example.kursed.accountant.dto.SignedContract;
import com.example.kursed.payment.dto.PaymentPeriodicity;
import com.example.kursed.student.dto.StudentRow;
import com.example.kursed.accountant.repository.AccountantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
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
    private static final String LOCK_ACTIVE_STUDENT = """
        SELECT s.student_id FROM public.student s
        JOIN public.user_role r ON r.account_id = s.account_id AND r.role_name = 'STUDENT'
        WHERE s.student_id = ?
        FOR UPDATE OF s FOR SHARE OF r
        """;
    private static final String HAS_CONTRACT = """
        SELECT EXISTS (SELECT 1 FROM public.contract WHERE student_id = ?)
        """;
    private static final String INSERT_CONTRACT = """
        INSERT INTO public.contract (
            student_id, educational_program_id, order_id, contract_number, conclusion_date, amount, start_date, end_date,
            payment_periodicity
        )
        SELECT s.student_id, e.educational_program_id, template.order_id,
               format('Д-%s-%s', extract(year FROM CURRENT_DATE)::integer, s.record_book_number),
               CURRENT_DATE, template.amount, CURRENT_DATE, (CURRENT_DATE + interval '4 years')::date,
               ?::public.payment_periodicity
        FROM public.student s
        JOIN public.student_enrollment e USING (student_id)
        JOIN public.application a USING (application_id)
        JOIN public.admission_campaign campaign USING (admission_campaign_id)
        CROSS JOIN LATERAL (
            SELECT c.order_id, c.amount
            FROM public.contract c
            JOIN public.enrollment_order o USING (order_id)
            WHERE c.educational_program_id = e.educational_program_id
              AND o.order_type = 'ENROLLMENT' AND o.order_date BETWEEN campaign.start_date AND campaign.end_date
              AND c.conclusion_date <= CURRENT_DATE
            ORDER BY c.conclusion_date DESC, c.contract_id
            LIMIT 1
        ) template
        WHERE s.student_id = ?
        RETURNING contract_id, contract_number, start_date, end_date, amount
        """;

    private static final String SELECT_ACTIVE_STUDENTS_BY_SPECIALITY = """
        SELECT listed.*
        FROM public.kk_student_list(?) listed
        JOIN public.student s USING (student_id)
        JOIN public.user_role r ON r.account_id = s.account_id AND r.role_name = 'STUDENT'
        LEFT JOIN public.contract c ON c.student_id = s.student_id
        WHERE coalesce((c.student_id IS NOT NULL) = ?, true)
        ORDER BY listed.surname NULLS LAST, listed.given_name NULLS LAST, listed.student_id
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
    private static final String COLUMN_CONTRACT_ID = "contract_id";
    private static final String COLUMN_CONTRACT_NUMBER = "contract_number";
    private static final String COLUMN_START_DATE = "start_date";
    private static final String COLUMN_END_DATE = "end_date";
    private static final String COLUMN_AMOUNT = "amount";

    private static final RowMapper<StudentRow> STUDENT_ROW = (rs, row) -> new StudentRow(
        rs.getObject(COLUMN_STUDENT_ID, UUID.class), rs.getString(COLUMN_GIVEN_NAME), rs.getString(COLUMN_SURNAME),
        rs.getString(COLUMN_PATRONYMIC), rs.getBigDecimal(COLUMN_RATING), rs.getString(COLUMN_DIRECTION_CODE),
        rs.getString(COLUMN_GROUP_NAME), rs.getLong(COLUMN_TOTAL_SCORE), rs.getBigDecimal(COLUMN_PAID_THIS_YEAR));

    @Override
    public Optional<Contract> findContract(UUID studentId, String directionCode) {
        return jdbc.query(SELECT_PAYMENT_CONTRACT_BY_STUDENT_ID_AND_DIRECTION, (rs, row) ->
            new Contract(rs.getString(COLUMN_GIVEN_NAME), rs.getString(COLUMN_SURNAME), rs.getString(COLUMN_PATRONYMIC),
                rs.getInt(COLUMN_DURATION_DAYS), rs.getBigDecimal(COLUMN_TOTAL_COST), rs.getString(COLUMN_DIRECTION_CODE)),
            studentId, directionCode).stream().findFirst();
    }

    @Override
    public boolean lockActiveStudent(UUID studentId) {
        return !jdbc.queryForList(LOCK_ACTIVE_STUDENT, UUID.class, studentId).isEmpty();
    }

    @Override
    public boolean hasContract(UUID studentId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(HAS_CONTRACT, Boolean.class, studentId));
    }

    @Override
    public Optional<SignedContract> insertContract(UUID studentId, PaymentPeriodicity paymentPeriodicity) {
        return jdbc.query(INSERT_CONTRACT, (rs, row) -> new SignedContract(
            rs.getObject(COLUMN_CONTRACT_ID, UUID.class), rs.getString(COLUMN_CONTRACT_NUMBER),
            rs.getObject(COLUMN_START_DATE, LocalDate.class), rs.getObject(COLUMN_END_DATE, LocalDate.class),
            rs.getBigDecimal(COLUMN_AMOUNT), paymentPeriodicity), paymentPeriodicity.name(), studentId).stream().findFirst();
    }

    @Override
    public List<StudentRow> listActiveStudents(String specialityCode, Boolean hasContract) {
        return jdbc.query(SELECT_ACTIVE_STUDENTS_BY_SPECIALITY, STUDENT_ROW, specialityCode, hasContract);
    }
}
