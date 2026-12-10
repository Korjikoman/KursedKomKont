package com.example.kursed.accountant.dto;

import java.util.UUID;

public record UserData(
    UUID userId,
    String login,
    String name,
    String surname,
    String patronymic
) {}
