package com.example.kursed.accountant.dto;

import java.time.LocalDate;

public record PeriodDto(
    LocalDate start,
    LocalDate finish
) {
}
