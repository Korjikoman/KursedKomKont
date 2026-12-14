package com.example.kursed.payment.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Оплата ежемесячно, раз в семестр, раз в год или одним взносом за весь срок")
public enum PaymentPeriodicity {
    MONTHLY(1), SEMESTER(6), YEARLY(12), FULL_TERM(0);

    private final int monthsBetweenPayments;

    PaymentPeriodicity(int monthsBetweenPayments) {
        this.monthsBetweenPayments = monthsBetweenPayments;
    }

    public int monthsBetweenPayments() {
        return monthsBetweenPayments;
    }
}
