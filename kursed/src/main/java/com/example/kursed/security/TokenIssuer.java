package com.example.kursed.security;

import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
class TokenIssuer {
    private static final Duration ACCESS_LIFETIME = Duration.ofHours(1);
    private static final Duration REFRESH_LIFETIME = Duration.ofDays(30);
    private static final JwsHeader RS256 = JwsHeader.with(SignatureAlgorithm.RS256).build();

    private final JwtEncoder encoder;

    String accessToken(UUID accountId) {
        return issue(accountId, JwtConfig.ACCESS_AUDIENCE, ACCESS_LIFETIME);
    }

    String refreshToken(UUID accountId) {
        return issue(accountId, JwtConfig.REFRESH_AUDIENCE, REFRESH_LIFETIME);
    }

    private String issue(UUID accountId, String audience, Duration lifetime) {
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        JwtClaimsSet claims = JwtClaimsSet.builder()
            .issuer(JwtConfig.ISSUER)
            .subject(accountId.toString())
            .audience(List.of(audience))
            .id(UUID.randomUUID().toString())
            .issuedAt(now)
            .expiresAt(now.plus(lifetime))
            .build();
        return encoder.encode(JwtEncoderParameters.from(RS256, claims)).getTokenValue();
    }
}
