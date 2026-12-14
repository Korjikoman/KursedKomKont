package com.example.kursed.security.auth;

import com.example.kursed.security.auth.dto.AccessToken;
import com.example.kursed.security.auth.dto.CurrentAccount;
import com.example.kursed.security.auth.dto.LoginRequest;
import com.example.kursed.security.auth.dto.LoginTokens;
import com.example.kursed.security.auth.dto.RefreshRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@Tag(name = "Авторизация")
public interface AuthController {
    String LOGIN_PATH = "/auth/login";
    String REFRESH_PATH = "/auth/refresh";
    String ME_PATH = "/auth/me";

    @Operation(summary = "Получить access-токен и refresh-токен")
    @SecurityRequirements
    @PostMapping(path = LOGIN_PATH, consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<LoginTokens> login(@RequestBody LoginRequest request);

    @Operation(summary = "Обновить access-токен")
    @SecurityRequirements
    @PostMapping(path = REFRESH_PATH, consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<AccessToken> refresh(@RequestBody RefreshRequest request);

    @Operation(summary = "Получить текущую учётную запись и её роли")
    @GetMapping(ME_PATH)
    CurrentAccount me();
}
