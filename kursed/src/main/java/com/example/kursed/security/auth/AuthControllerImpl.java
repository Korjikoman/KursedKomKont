package com.example.kursed.security.auth;

import com.example.kursed.security.Access;
import com.example.kursed.security.auth.dto.AccessToken;
import com.example.kursed.security.auth.dto.CurrentAccount;
import com.example.kursed.security.auth.dto.LoginRequest;
import com.example.kursed.security.auth.dto.LoginTokens;
import com.example.kursed.security.auth.dto.RefreshRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AuthControllerImpl implements AuthController {
    private final AuthService auth;

    @Override
    public ResponseEntity<LoginTokens> login(LoginRequest request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(auth.login(request));
    }

    @Override
    public ResponseEntity<AccessToken> refresh(RefreshRequest request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(auth.refresh(request));
    }

    @Override
    public CurrentAccount me() {
        var account = Access.currentAccount();
        return new CurrentAccount(account.accountId(), account.getUsername(), account.roles());
    }
}
