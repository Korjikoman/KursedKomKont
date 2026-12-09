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
    private static final UUID DEMO_APPLICANT_ID = UUID.fromString("d90a72ce-bf2c-5e0d-9fb9-836159aacf31");
    private static final String ADMIN_LOGIN_PROPERTY = "${KOMKONT_ADMIN_LOGIN:}";
    private static final String ADMIN_PASSWORD_PROPERTY = "${KOMKONT_ADMIN_PASSWORD:}";
    private static final String DEMO_PROFILE = "dev";
    private static final String DEMO_PASSWORD = "KomKont-local-2026";
    private static final String DEMO_APPLICANT_LOGIN = "demo.applicant";
    private static final String DEMO_STUDENT_LOGIN = "demo.student";
    private static final String DEMO_ADMISSIONS_LOGIN = "demo.admissions";
    private static final String DEMO_ACCOUNTANT_LOGIN = "demo.accountant";
    private static final String DEMO_ADMIN_LOGIN = "demo.admin";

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
    @Profile(DEMO_PROFILE)
    ApplicationRunner demoAccounts(AccountRepository accounts, PasswordEncoder encoder) {
        return args -> {
            String password = encoder.encode(DEMO_PASSWORD);
            accounts.addIfMissing(DEMO_APPLICANT_LOGIN, password, DEMO_APPLICANT_ID, Role.APPLICANT);
            accounts.addIfMissing(DEMO_STUDENT_LOGIN, password, DEMO_APPLICANT_ID, Role.STUDENT);
            accounts.addIfMissing(DEMO_ADMISSIONS_LOGIN, password, null, Role.ADMISSIONS);
            accounts.addIfMissing(DEMO_ACCOUNTANT_LOGIN, password, null, Role.ACCOUNTANT);
            accounts.addIfMissing(DEMO_ADMIN_LOGIN, password, null, Role.ADMIN);
        };
    }
}
