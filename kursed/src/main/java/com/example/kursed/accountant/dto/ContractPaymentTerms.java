package com.example.kursed.accountant.dto;

import com.example.kursed.payment.dto.PaymentPeriodicity;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Условия оплаты при заключении договора")
public record ContractPaymentTerms(
    @Schema(description = "Выбранная периодичность оплаты", requiredMode = Schema.RequiredMode.REQUIRED)
    PaymentPeriodicity paymentPeriodicity
) {}
