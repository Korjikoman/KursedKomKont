package com.example.kursed.payment.service.impl;

import com.example.kursed.payment.dto.Balance;
import com.example.kursed.payment.dto.Contract;
import com.example.kursed.payment.dto.Installment;
import com.example.kursed.payment.dto.PaymentPeriodicity;
import com.example.kursed.payment.dto.Receipt;
import com.example.kursed.payment.repository.PaymentRepository;
import com.example.kursed.payment.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {
    private static final int MONEY_SCALE = 2;
    private static final int INSTALLMENT_DIVISION_SCALE = 12;

    private final PaymentRepository payments;

    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Map<UUID, Balance> getBalances(List<UUID> studentIds) {
        if (studentIds.isEmpty()) {
            return Map.of();
        }
        List<Contract> contracts = payments.findContracts(studentIds);
        if (contracts.isEmpty()) {
            return Map.of();
        }
        List<UUID> contractIds = contracts.stream().map(Contract::contractId).toList();
        Map<UUID, BigDecimal> receipts = payments.findReceipts(contractIds).stream()
            .collect(Collectors.toMap(Receipt::contractId, Receipt::paidAmount));
        List<UUID> legacyContractIds = contracts.stream()
            .filter(contract -> !contract.agreedSchedule() && contract.paymentPeriodicity() != null)
            .map(Contract::contractId).toList();
        Map<UUID, List<Installment>> schedules = legacyContractIds.isEmpty() ? Map.of() : payments.findSchedule(legacyContractIds).stream()
            .collect(Collectors.groupingBy(Installment::contractId));

        Map<UUID, Balance> balances = new HashMap<>();
        for (Contract contract : contracts) {
            Balance balance = calculate(contract, receipts.getOrDefault(contract.contractId(), BigDecimal.ZERO),
                schedules.getOrDefault(contract.contractId(), List.of()));
            balances.merge(contract.studentId(), balance, this::combine);
        }
        return balances;
    }

    private Balance calculate(Contract contract, BigDecimal paid, List<Installment> legacySchedule) {
        BigDecimal remaining = contract.totalCost().subtract(paid).max(BigDecimal.ZERO);
        List<Installment> schedule = contract.agreedSchedule() ? agreedSchedule(contract) : legacySchedule;
        if (schedule.isEmpty()) {
            BigDecimal debt = remaining.signum() == 0 || contract.startDate().isAfter(contract.asOf())
                ? BigDecimal.ZERO : null;
            return new Balance(paid, remaining, null, debt, contract.paymentPeriodicity());
        }
        BigDecimal legacyInstallment = contract.agreedSchedule() ? null : typicalInstallment(schedule, contract.totalCost());
        BigDecimal due = BigDecimal.ZERO;
        YearMonth lastPaid = null;

        // Начисляем только наступившие платежи, а последний период закрывает остаток договора.
        for (int index = 0; index < schedule.size(); index++) {
            Installment period = schedule.get(index);
            if (period.dueDate().isAfter(contract.asOf())) {
                break;
            }
            due = amountDue(contract, index + 1, schedule.size(), legacyInstallment);
            if (due.compareTo(paid) <= 0) {
                lastPaid = YearMonth.from(period.dueDate());
            }
        }
        return new Balance(paid, remaining, lastPaid, due.subtract(paid).max(BigDecimal.ZERO),
            contract.paymentPeriodicity());
    }

    private List<Installment> agreedSchedule(Contract contract) {
        LocalDate start = contract.startDate();
        if (contract.paymentPeriodicity() == PaymentPeriodicity.FULL_TERM) {
            return List.of(new Installment(contract.contractId(), start, null));
        }
        List<Installment> schedule = new ArrayList<>();
        int step = contract.paymentPeriodicity().monthsBetweenPayments();
        // Считаем от даты начала и исключаем дату окончания, чтобы не добавить лишний взнос.
        for (int offset = 0; ; offset += step) {
            LocalDate due = start.plusMonths(offset);
            if (!due.isBefore(contract.endDate())) {
                return schedule;
            }
            schedule.add(new Installment(contract.contractId(), due, null));
        }
    }

    private BigDecimal amountDue(Contract contract, int periodsDue, int periods, BigDecimal legacyInstallment) {
        BigDecimal total = contract.totalCost();
        if (periodsDue == periods) {
            return total;
        }
        BigDecimal count = BigDecimal.valueOf(periodsDue);
        if (contract.agreedSchedule()) {
            return total.multiply(count).divide(BigDecimal.valueOf(periods), MONEY_SCALE, RoundingMode.HALF_UP);
        }
        return legacyInstallment.multiply(count).setScale(MONEY_SCALE, RoundingMode.HALF_UP).min(total);
    }

    private BigDecimal typicalInstallment(List<Installment> schedule, BigDecimal total) {
        // При одинаковой частоте берём большую типичную сумму, как MODE в исходном SQL.
        return schedule.stream().map(Installment::recordedAmount).filter(Objects::nonNull)
            .map(BigDecimal::stripTrailingZeros)
            .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()))
            .entrySet().stream()
            .max(Comparator.<Map.Entry<BigDecimal, Long>>comparingLong(Map.Entry::getValue)
                .thenComparing(Map.Entry::getKey))
            .map(Map.Entry::getKey)
            .orElseGet(() -> total.divide(BigDecimal.valueOf(schedule.size()), INSTALLMENT_DIVISION_SCALE, RoundingMode.HALF_UP));
    }

    private Balance combine(Balance first, Balance second) {
        YearMonth latest = first.lastPaidMonth();
        if (latest == null || (second.lastPaidMonth() != null && second.lastPaidMonth().isAfter(latest))) {
            latest = second.lastPaidMonth();
        }
        BigDecimal debt = first.debt() == null || second.debt() == null ? null : first.debt().add(second.debt());
        PaymentPeriodicity periodicity = first.paymentPeriodicity() == second.paymentPeriodicity()
            ? first.paymentPeriodicity() : null;
        return new Balance(first.paid().add(second.paid()), first.remaining().add(second.remaining()), latest, debt, periodicity);
    }
}
