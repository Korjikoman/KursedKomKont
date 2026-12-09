package com.example.kursed.payment.service;

import com.example.kursed.payment.dto.Balance;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface PaymentService {
    /** Рассчитывает оплаченные суммы, остатки и просрочку по договорам каждого студента. */
    Map<UUID, Balance> getBalances(List<UUID> studentIds);
}
