package com.example.kursed.security;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Configuration(proxyBeanMethods = false)
@OpenAPIDefinition(info = @Info(title = "КомКонт API", version = "1.0"),
    security = @SecurityRequirement(name = "basicAuth"))
@SecurityScheme(name = "basicAuth", type = SecuritySchemeType.HTTP, scheme = "basic")
public class SecurityConfig {
    private static final String[] SWAGGER_PATHS = {"/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**"};
    private static final String ADMIN_PATH = "/admin/**";
    private static final String REGISTER_APPLICANT_PATH = "/applicant/documents/baseAdd";
    private static final String DOCUMENTS_PATH = "/applicant/documents/**";
    private static final String[] APPLICANT_PATHS = {"/applicants/rating", "/applicant/**"};
    private static final String[] ACCOUNTANT_PATHS = {"/accountant/**", "/booker/**"};
    private static final String STUDENT_PATH = "/student/**";
    private static final String ADMIN_WRITE_AUTHORITY = "ADMIN_READ_WRITE";
    private static final String ADMISSIONS_WRITE_AUTHORITY = "ADMISSIONS_READ_WRITE";
    private static final String APPLICANT_WRITE_AUTHORITY = "APPLICANT_READ_WRITE";
    private static final String ACTIVE_ACCOUNT_NOT_FOUND = "Active account not found";
    private static final String FORBIDDEN_RESPONSE_BODY = """
        {"responseCode":%s,"isError":true,"error":"Требуется авторизация с подходящей ролью"}
        """.formatted(HttpServletResponse.SC_FORBIDDEN);

    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http) throws Exception {
        return http
            .httpBasic(basic -> basic.authenticationEntryPoint((request, response, error) -> forbidden(response)))
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .csrf(AbstractHttpConfigurer::disable)
            .requestCache(AbstractHttpConfigurer::disable)
            .exceptionHandling(errors -> errors
                .authenticationEntryPoint((request, response, error) -> forbidden(response))
                .accessDeniedHandler((request, response, error) -> forbidden(response)))
            .authorizeHttpRequests(requests -> requests
                .requestMatchers(SWAGGER_PATHS).permitAll()
                .requestMatchers(HttpMethod.GET, ADMIN_PATH).hasRole(Role.ADMIN.name())
                .requestMatchers(ADMIN_PATH).hasAuthority(ADMIN_WRITE_AUTHORITY)
                .requestMatchers(HttpMethod.POST, REGISTER_APPLICANT_PATH)
                    .hasAnyAuthority(ADMISSIONS_WRITE_AUTHORITY, ADMIN_WRITE_AUTHORITY)
                .requestMatchers(DOCUMENTS_PATH)
                    .hasAnyAuthority(ADMISSIONS_WRITE_AUTHORITY, APPLICANT_WRITE_AUTHORITY, ADMIN_WRITE_AUTHORITY)
                .requestMatchers(APPLICANT_PATHS).hasAnyRole(Role.APPLICANT.name(), Role.ADMISSIONS.name(), Role.ADMIN.name())
                .requestMatchers(ACCOUNTANT_PATHS).hasAnyRole(Role.ACCOUNTANT.name(), Role.ADMIN.name())
                .requestMatchers(STUDENT_PATH).hasAnyRole(Role.STUDENT.name(), Role.ADMIN.name())
                .anyRequest().denyAll())
            .build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    UserDetailsService accountDetails(AccountRepository accounts) {
        return login -> accounts.findActive(login.toLowerCase(Locale.ROOT))
            .map(AccountPrincipal::new)
            .orElseThrow(() -> new UsernameNotFoundException(ACTIVE_ACCOUNT_NOT_FOUND));
    }

    private void forbidden(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(FORBIDDEN_RESPONSE_BODY);
    }
}
