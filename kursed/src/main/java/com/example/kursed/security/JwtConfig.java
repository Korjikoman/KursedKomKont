package com.example.kursed.security;

import com.example.kursed.common.Input;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.converter.RsaKeyConverters;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Configuration(proxyBeanMethods = false)
class JwtConfig {
    static final String ISSUER = "komkont";
    static final String ACCESS_AUDIENCE = "komkont-api";
    static final String REFRESH_AUDIENCE = "komkont-refresh";
    static final String ACCESS_DECODER = "accessJwtDecoder";
    static final String REFRESH_DECODER = "refreshJwtDecoder";

    private static final String RSA = "RSA";
    private static final int RSA_KEY_BITS = 2048;
    private static final String DEV_PROFILE = "dev";
    private static final String PRIVATE_KEY = "${KOMKONT_JWT_PRIVATE_KEY:}";
    private static final String PUBLIC_KEY = "${KOMKONT_JWT_PUBLIC_KEY:}";
    private static final String KEYS_REQUIRED = "Укажите KOMKONT_JWT_PRIVATE_KEY и KOMKONT_JWT_PUBLIC_KEY";
    private static final String INVALID_KEYS = "Для JWT нужна одна пара RSA-ключей длиной от 2048 бит";

    @Bean
    KeyPair jwtKeyPair(Environment environment, @Value(PRIVATE_KEY) String privatePath,
                       @Value(PUBLIC_KEY) String publicPath) throws GeneralSecurityException, IOException {
        if (privatePath.isBlank() && publicPath.isBlank() && environment.acceptsProfiles(Profiles.of(DEV_PROFILE))) {
            KeyPairGenerator generator = KeyPairGenerator.getInstance(RSA);
            generator.initialize(RSA_KEY_BITS);
            return generator.generateKeyPair();
        }
        if (privatePath.isBlank() || publicPath.isBlank()) {
            throw new IllegalStateException(KEYS_REQUIRED);
        }
        try (var privatePem = Files.newInputStream(Path.of(privatePath));
             var publicPem = Files.newInputStream(Path.of(publicPath))) {
            RSAPrivateKey privateKey = RsaKeyConverters.pkcs8().convert(privatePem);
            RSAPublicKey publicKey = RsaKeyConverters.x509().convert(publicPem);
            if (!privateKey.getModulus().equals(publicKey.getModulus())
                    || publicKey.getModulus().bitLength() < RSA_KEY_BITS) {
                throw new IllegalStateException(INVALID_KEYS);
            }
            return new KeyPair(publicKey, privateKey);
        }
    }

    @Bean
    JwtEncoder jwtEncoder(KeyPair jwtKeyPair) {
        RSAKey signingKey = new RSAKey.Builder((RSAPublicKey) jwtKeyPair.getPublic())
            .privateKey(jwtKeyPair.getPrivate()).build();
        return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(signingKey)));
    }

    @Bean(ACCESS_DECODER)
    JwtDecoder accessJwtDecoder(KeyPair jwtKeyPair) {
        return decoder(jwtKeyPair, ACCESS_AUDIENCE);
    }

    @Bean(REFRESH_DECODER)
    JwtDecoder refreshJwtDecoder(KeyPair jwtKeyPair) {
        return decoder(jwtKeyPair, REFRESH_AUDIENCE);
    }

    private JwtDecoder decoder(KeyPair keyPair, String audience) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withPublicKey((RSAPublicKey) keyPair.getPublic())
            .signatureAlgorithm(SignatureAlgorithm.RS256).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
            new JwtTimestampValidator(Duration.ZERO),
            new JwtIssuerValidator(ISSUER),
            new JwtClaimValidator<List<String>>(JwtClaimNames.AUD, List.of(audience)::equals),
            new JwtClaimValidator<Instant>(JwtClaimNames.EXP, expiresAt -> expiresAt != null),
            new JwtClaimValidator<String>(JwtClaimNames.SUB, id -> id != null && Input.uuidOrNull(id) != null)
        ));
        return decoder;
    }
}
