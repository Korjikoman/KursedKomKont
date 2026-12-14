package com.example.kursed.payment.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.YearMonth;

@Schema(description = "Сводный баланс оплаты и просрочки по договорам студента")
public record Balance(
    @Schema(description = "Сумма проведённых платежей")
    BigDecimal paid,
    @Schema(description = "Остаток к оплате по всем договорам")
    BigDecimal remaining,
    @Schema(description = "Последний полностью оплаченный период в формате год-месяц")
    YearMonth lastPaidMonth,
    @Schema(description = "Просроченная часть остатка, если график известен")
    BigDecimal debt,
    @Schema(description = "Периодичность оплаты, если условия известны")
    PaymentPeriodicity paymentPeriodicity
) {
    public static final Balance EMPTY = new Balance(BigDecimal.ZERO, BigDecimal.ZERO, null, BigDecimal.ZERO, null);
}
