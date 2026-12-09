package com.example.kursed.student.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(description = "Отчёт студента о платежах, остатке по договорам и просрочке")
public record PaymentReport(
    @Schema(description = "HTTP-статус операции")
    int responseCode,
    @Schema(description = "Краткая сводка об оплате и задолженности")
    String response,
    @Schema(description = "Фамилия, имя и отчество студента для отчёта")
    String fullName,
    @Schema(description = "Сумма проведённых платежей в рублях")
    BigDecimal paidAmount,
    @Schema(description = "Сумма, которую ещё нужно оплатить по договорам")
    BigDecimal remainingToPay,
    @Schema(description = "Последний полностью оплаченный период в формате год-месяц")
    String lastPaidMonth,
    @Schema(description = "Просроченная сумма, если график известен")
    BigDecimal debtAmount
) {}
