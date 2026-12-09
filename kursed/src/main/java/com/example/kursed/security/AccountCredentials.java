package com.example.kursed.security;

import com.example.kursed.common.Input;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

public final class AccountCredentials {
    private static final int MIN_LOGIN_LENGTH = 3;
    private static final int MAX_LOGIN_LENGTH = 100;
    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final int MAX_PASSWORD_BYTES = 72;
    private static final String LOGIN_PATTERN = "[a-z0-9._-]{" + MIN_LOGIN_LENGTH + "," + MAX_LOGIN_LENGTH + "}";
    private static final String INVALID_LOGIN = "Логин должен содержать от " + MIN_LOGIN_LENGTH + " до "
        + MAX_LOGIN_LENGTH + " латинских букв, цифр или знаков ._-";
    private static final String INVALID_PASSWORD = "Пароль должен содержать не менее " + MIN_PASSWORD_LENGTH
        + " символов и не более " + MAX_PASSWORD_BYTES + " байт";
    private static final String LOGIN_FIELD = "login";

    private AccountCredentials() {}

    public static String login(String login) {
        String normalized = Input.required(login, MAX_LOGIN_LENGTH, LOGIN_FIELD).toLowerCase(Locale.ROOT);
        if (!normalized.matches(LOGIN_PATTERN)) {
            throw Input.invalid(INVALID_LOGIN);
        }
        return normalized;
    }

    public static String password(String password) {
        if (password == null || password.isBlank() || password.length() < MIN_PASSWORD_LENGTH
                || password.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw Input.invalid(INVALID_PASSWORD);
        }
        return password;
    }
}
