package com.example.kursed.accountant.dto;

import com.example.kursed.payment.dto.PaymentPeriodicity;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Schema(description = "Подтверждение заключения договора на обучение")
public record SignedContract(
    @Schema(description = "UUID договора")
    UUID contractId,
    @Schema(description = "Номер договора")
    String contractNumber,
    @Schema(description = "Дата начала действия договора")
    LocalDate startDate,
    @Schema(description = "Дата окончания действия договора")
    LocalDate endDate,
    @Schema(description = "Полная стоимость по договору в рублях")
    BigDecimal totalCost,
    @Schema(description = "Периодичность оплаты, выбранная при заключении")
    PaymentPeriodicity paymentPeriodicity
) {}
