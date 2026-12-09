package com.example.kursed.payment.repository;

import com.example.kursed.payment.dto.Contract;
import com.example.kursed.payment.dto.Installment;
import com.example.kursed.payment.dto.Receipt;

import java.util.List;
import java.util.UUID;

public interface PaymentRepository {
    /** Читает договоры указанных студентов, заключённые к текущей дате. */
    List<Contract> findContracts(List<UUID> studentIds);

    /** Суммирует проведённые к текущей дате платежи по договорам. */
    List<Receipt> findReceipts(List<UUID> contractIds);

    /** Загружает даты и суммы взносов для расчёта просрочки по договорам. */
    List<Installment> findSchedule(List<UUID> contractIds);
}
