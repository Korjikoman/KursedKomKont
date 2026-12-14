package com.example.kursed.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.UUID;

@Configuration(proxyBeanMethods = false)
public class AccountSetup {
    private static final UUID EXAMPLE_APPLICANT_ID = UUID.fromString("d90a72ce-bf2c-5e0d-9fb9-836159aacf31");
    private static final String ADMIN_LOGIN_PROPERTY = "${KOMKONT_ADMIN_LOGIN:}";
    private static final String ADMIN_PASSWORD_PROPERTY = "${KOMKONT_ADMIN_PASSWORD:}";
    private static final String DEV_PROFILE = "dev";
    private static final String DEV_PASSWORD = "Kedr7!Volna42#";
    private static final String APPLICANT_LOGIN = "applicant";
    private static final String STUDENT_LOGIN = "student";
    private static final String ADMISSIONS_LOGIN = "admissions";
    private static final String ACCOUNTANT_LOGIN = "accountant";
    private static final String ADMIN_LOGIN = "admin";

    @Bean
    ApplicationRunner initialAdmin(AccountRepository accounts, PasswordEncoder encoder,
                                   @Value(ADMIN_LOGIN_PROPERTY) String login,
                                   @Value(ADMIN_PASSWORD_PROPERTY) String password) {
        return args -> {
            if (login.isEmpty() && password.isEmpty()) {
                return;
            }
            accounts.addIfMissing(AccountCredentials.login(login),
                encoder.encode(AccountCredentials.password(password)), null, Role.ADMIN);
        };
    }

    @Bean
    @Profile(DEV_PROFILE)
    ApplicationRunner developmentAccounts(AccountRepository accounts, PasswordEncoder encoder) {
        return args -> {
            String passwordHash = encoder.encode(DEV_PASSWORD);
            accounts.enablePreparedAccounts(passwordHash);
            accounts.addIfMissing(APPLICANT_LOGIN, passwordHash, EXAMPLE_APPLICANT_ID, Role.APPLICANT);
            accounts.addIfMissing(STUDENT_LOGIN, passwordHash, EXAMPLE_APPLICANT_ID, Role.STUDENT);
            accounts.addIfMissing(ADMISSIONS_LOGIN, passwordHash, null, Role.ADMISSIONS);
            accounts.addIfMissing(ACCOUNTANT_LOGIN, passwordHash, null, Role.ACCOUNTANT);
            accounts.addIfMissing(ADMIN_LOGIN, passwordHash, null, Role.ADMIN);
        };
    }
}
