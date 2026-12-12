package com.example.kursed.security;

import com.example.kursed.security.auth.AuthService;
import com.example.kursed.security.auth.dto.AccessToken;
import com.example.kursed.security.auth.dto.LoginRequest;
import com.example.kursed.security.auth.dto.LoginTokens;
import com.example.kursed.security.auth.dto.RefreshRequest;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
class AuthServiceImpl implements AuthService {
    private static final String INVALID_CREDENTIALS = "Неверный логин или пароль";
    private static final String INVALID_REFRESH = "Недействительный или просроченный refresh-токен";
    private static final int MAX_REFRESH_TOKEN_LENGTH = 4096;

    private final AuthenticationManager authenticationManager;
    private final JwtDecoder refreshDecoder;
    private final TokenIssuer tokens;
    private final AccountRepository accounts;

    AuthServiceImpl(AuthenticationManager authenticationManager, @Qualifier(JwtConfig.REFRESH_DECODER) JwtDecoder refreshDecoder,
                    TokenIssuer tokens, AccountRepository accounts) {
        this.authenticationManager = authenticationManager;
        this.refreshDecoder = refreshDecoder;
        this.tokens = tokens;
        this.accounts = accounts;
    }

    @Override
    public LoginTokens login(LoginRequest request) {
        String login = AccountCredentials.login(request.login());
        String password = AccountCredentials.password(request.password());
        try {
            var authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(login, password));
            UUID accountId = ((AccountPrincipal) authentication.getPrincipal()).accountId();
            return new LoginTokens(tokens.accessToken(accountId), tokens.refreshToken(accountId));
        } catch (BadCredentialsException ignored) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, INVALID_CREDENTIALS);
        }
    }

    @Override
    public AccessToken refresh(RefreshRequest request) {
        String refreshToken = request.refreshToken();
        if (refreshToken == null || refreshToken.isBlank() || refreshToken.length() > MAX_REFRESH_TOKEN_LENGTH) {
            throw invalidRefresh();
        }
        UUID accountId;
        try {
            accountId = UUID.fromString(refreshDecoder.decode(refreshToken).getSubject());
        } catch (JwtException ignored) {
            throw invalidRefresh();
        }
        accounts.findActive(accountId).orElseThrow(this::invalidRefresh);
        return new AccessToken(tokens.accessToken(accountId));
    }

    private ResponseStatusException invalidRefresh() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, INVALID_REFRESH);
    }
}
