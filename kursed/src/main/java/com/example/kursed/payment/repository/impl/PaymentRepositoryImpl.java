package com.example.kursed.payment.repository.impl;

import com.example.kursed.payment.dto.Contract;
import com.example.kursed.payment.dto.Installment;
import com.example.kursed.payment.dto.PaymentPeriodicity;
import com.example.kursed.payment.dto.Receipt;
import com.example.kursed.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.SqlArrayValue;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class PaymentRepositoryImpl implements PaymentRepository {
    private final JdbcTemplate jdbc;

    private static final String UUID_ARRAY_ELEMENT_TYPE = "uuid";

    private static final String SELECT_PAYMENT_CONTRACTS_BY_STUDENT_IDS = """
        SELECT details.*, c.end_date, c.payment_periodicity IS NOT NULL AS agreed_schedule,
               coalesce(c.payment_periodicity,
                        public.kk_recorded_payment_periodicity(c.contract_id, details.as_of)) AS payment_periodicity
        FROM public.kk_payment_contracts(?) details
        JOIN public.contract c USING (contract_id)
        """;

    private static final String SELECT_PAYMENT_RECEIPTS_BY_CONTRACT_IDS = """
        SELECT * FROM public.kk_payment_receipts(?)
        """;

    private static final String SELECT_PAYMENT_SCHEDULE_BY_CONTRACT_IDS = """
        SELECT * FROM public.kk_payment_schedule(?)
        """;

    private static final String COLUMN_CONTRACT_ID = "contract_id";
    private static final String COLUMN_STUDENT_ID = "student_id";
    private static final String COLUMN_TOTAL_COST = "total_cost";
    private static final String COLUMN_START_DATE = "start_date";
    private static final String COLUMN_END_DATE = "end_date";
    private static final String COLUMN_AS_OF = "as_of";
    private static final String COLUMN_PERIODICITY = "payment_periodicity";
    private static final String COLUMN_AGREED_SCHEDULE = "agreed_schedule";
    private static final String COLUMN_PAID_AMOUNT = "paid_amount";
    private static final String COLUMN_DUE_ON = "due_on";
    private static final String COLUMN_RECORDED_AMOUNT = "recorded_amount";

    @Override
    public List<Contract> findContracts(List<UUID> studentIds) {
        return jdbc.query(SELECT_PAYMENT_CONTRACTS_BY_STUDENT_IDS, (rs, row) -> {
            String periodicity = rs.getString(COLUMN_PERIODICITY);
            return new Contract(
                rs.getObject(COLUMN_CONTRACT_ID, UUID.class), rs.getObject(COLUMN_STUDENT_ID, UUID.class),
                rs.getBigDecimal(COLUMN_TOTAL_COST), rs.getObject(COLUMN_START_DATE, LocalDate.class),
                rs.getObject(COLUMN_END_DATE, LocalDate.class), rs.getObject(COLUMN_AS_OF, LocalDate.class),
                periodicity == null ? null : PaymentPeriodicity.valueOf(periodicity), rs.getBoolean(COLUMN_AGREED_SCHEDULE));
        }, new SqlArrayValue(UUID_ARRAY_ELEMENT_TYPE, studentIds.toArray()));
    }

    @Override
    public List<Receipt> findReceipts(List<UUID> contractIds) {
        return jdbc.query(SELECT_PAYMENT_RECEIPTS_BY_CONTRACT_IDS, (rs, row) ->
            new Receipt(rs.getObject(COLUMN_CONTRACT_ID, UUID.class), rs.getBigDecimal(COLUMN_PAID_AMOUNT)),
            new SqlArrayValue(UUID_ARRAY_ELEMENT_TYPE, contractIds.toArray()));
    }

    @Override
    public List<Installment> findSchedule(List<UUID> contractIds) {
        return jdbc.query(SELECT_PAYMENT_SCHEDULE_BY_CONTRACT_IDS, (rs, row) -> new Installment(
            rs.getObject(COLUMN_CONTRACT_ID, UUID.class), rs.getObject(COLUMN_DUE_ON, LocalDate.class),
            rs.getBigDecimal(COLUMN_RECORDED_AMOUNT)), new SqlArrayValue(UUID_ARRAY_ELEMENT_TYPE, contractIds.toArray()));
    }
}
