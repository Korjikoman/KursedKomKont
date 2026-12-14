package com.example.kursed.accountant.dto;

import com.example.kursed.payment.dto.PaymentPeriodicity;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(description = "Строка бухгалтерского отчёта об остатке к оплате и просрочке")
public record Debtor(
    @Schema(description = "Имя студента")
    String studentName,
    @Schema(description = "Фамилия студента")
    String studentSurname,
    @Schema(description = "Отчество студента")
    String studentPatronymic,
    @Schema(description = "Сумма просрочки в рублях. Без графика значение отсутствует")
    BigDecimal debt,
    @Schema(description = "Весь остаток к оплате по договорам студента в рублях, включая будущие взносы")
    BigDecimal remainingToPay,
    @Schema(description = "Периодичность оплаты по договору или по данным предыдущих платежей")
    PaymentPeriodicity paymentPeriodicity,
    @Schema(description = "Код направления подготовки студента")
    String directionCode,
    @Schema(description = "Название учебной группы")
    String group
) {}
