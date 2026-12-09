package com.example.kursed.payment.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Schema(description = "Период графика оплаты для расчёта просрочки по договору")
public record Installment(
    @Schema(description = "UUID договора об оплате")
    UUID contractId,
    @Schema(description = "Дата, к которой должен быть внесён взнос")
    LocalDate dueDate,
    @Schema(description = "Сумма по записям платежей за период, если такие записи есть")
    BigDecimal recordedAmount
) {}
