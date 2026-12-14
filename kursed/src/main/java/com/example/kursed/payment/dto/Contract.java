package com.example.kursed.payment.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Schema(description = "Данные договора, необходимые для расчёта оплаты и просрочки")
public record Contract(
    @Schema(description = "UUID договора для сопоставления с платежами и графиком")
    UUID contractId,
    @Schema(description = "UUID студента")
    UUID studentId,
    @Schema(description = "Полная стоимость обучения по договору в рублях")
    BigDecimal totalCost,
    @Schema(description = "Дата начала действия договора")
    LocalDate startDate,
    @Schema(description = "Дата окончания действия договора")
    LocalDate endDate,
    @Schema(description = "Дата, на которую рассчитывается баланс")
    LocalDate asOf,
    @Schema(description = "Периодичность оплаты по договору или по предыдущим платежам")
    PaymentPeriodicity paymentPeriodicity,
    @Schema(description = "Периодичность закреплена в договоре при заключении")
    boolean agreedSchedule
) {}
