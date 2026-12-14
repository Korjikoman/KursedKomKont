package com.example.kursed.accountant.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

@Schema(description = "Отчёт по должникам с итогами по выбранной специальности")
public record DebtorsDto(
    @Schema(description = "Студенты с неоплаченным остатком по договору")
    List<Debtor> debtor,
    @Schema(description = "Сумма рассчитанной просрочки по договорам с графиком")
    BigDecimal totalDebt,
    @Schema(description = "Весь остаток к оплате всех должников в отчёте, включая будущие взносы")
    BigDecimal totalRemainingToPay
) {
    public DebtorsDto(List<Debtor> debtor) {
        this(List.copyOf(debtor),
            debtor.stream().map(Debtor::debt).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add),
            debtor.stream().map(Debtor::remainingToPay).reduce(BigDecimal.ZERO, BigDecimal::add));
    }
}
