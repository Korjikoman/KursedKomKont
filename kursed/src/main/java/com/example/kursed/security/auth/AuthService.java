package com.example.kursed.security.auth;

import com.example.kursed.security.auth.dto.AccessToken;
import com.example.kursed.security.auth.dto.LoginRequest;
import com.example.kursed.security.auth.dto.LoginTokens;
import com.example.kursed.security.auth.dto.RefreshRequest;

public interface AuthService {
    /** Проверяет логин и пароль и выдаёт пару токенов. */
    LoginTokens login(LoginRequest request);

    /** Проверяет refresh-токен и выдаёт новый access-токен. */
    AccessToken refresh(RefreshRequest request);
}
