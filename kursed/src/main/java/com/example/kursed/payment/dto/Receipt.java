package com.example.kursed.payment.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.UUID;

@Schema(description = "Сумма фактически проведённых платежей по договору на дату расчёта")
public record Receipt(
    @Schema(description = "UUID договора об оплате")
    UUID contractId,
    @Schema(description = "Сумма проведённых платежей в рублях")
    BigDecimal paidAmount
) {}
