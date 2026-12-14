package com.example.kursed.security;

import com.example.kursed.security.auth.AuthController;
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.web.SecurityFilterChain;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;

@Configuration(proxyBeanMethods = false)
@OpenAPIDefinition(info = @Info(title = "КомКонт API", version = "1.0"),
    security = @SecurityRequirement(name = SecurityConfig.BEARER_AUTH))
@SecurityScheme(name = SecurityConfig.BEARER_AUTH, type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class SecurityConfig {
    static final String BEARER_AUTH = "bearerAuth";
    private static final String[] FRONTEND_PATHS = {"/", "/index.html", "/style.css", "/api.js", "/app.js"};
    private static final String[] SWAGGER_PATHS = {"/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**"};
    private static final String ADMIN_PATH = "/admin/**";
    private static final String EMPLOYEE_LOOKUP_PATH = "/admin/employees/get";
    private static final String DOCUMENT_PROFILE_PATH = "/applicant/documents/profile/{applicantId}";
    private static final String DOCUMENTS_PATH = "/applicant/documents/**";
    private static final String ADMISSIONS_CATALOG_PATH = "/admissions/**";
    private static final String[] APPLICANT_PATHS = {"/applicants/rating", "/applicant/**"};
    private static final String[] ACCOUNTANT_PATHS = {"/accountant/**", "/booker/**"};
    private static final String CONTRACT_SIGN_PATH = "/accountant/documents/payment/{studentId}";
    private static final String STUDENT_PATH = "/student/**";
    private static final String ADMIN_WRITE_AUTHORITY = "ADMIN_READ_WRITE";
    private static final String ADMISSIONS_WRITE_AUTHORITY = "ADMISSIONS_READ_WRITE";
    private static final String ACCOUNTANT_WRITE_AUTHORITY = "ACCOUNTANT_READ_WRITE";
    private static final String ACTIVE_ACCOUNT_NOT_FOUND = "Active account not found";
    private static final String FORBIDDEN_RESPONSE_BODY = """
        {"responseCode":%s,"isError":true,"error":"Требуется авторизация с подходящей ролью"}
        """.formatted(HttpServletResponse.SC_FORBIDDEN);

    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http, @Qualifier(JwtConfig.ACCESS_DECODER) JwtDecoder decoder,
                                    AccountRepository accounts) throws Exception {
        return http
            .oauth2ResourceServer(resource -> resource.jwt(jwt -> jwt.decoder(decoder).jwtAuthenticationConverter(token -> {
                var account = accounts.findActive(UUID.fromString(token.getSubject()))
                    .map(AccountPrincipal::new)
                    .orElseThrow(() -> new InvalidBearerTokenException(ACTIVE_ACCOUNT_NOT_FOUND));
                account.eraseCredentials();
                return UsernamePasswordAuthenticationToken.authenticated(account, null, account.getAuthorities());
            })))
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .csrf(AbstractHttpConfigurer::disable)
            .requestCache(AbstractHttpConfigurer::disable)
            .exceptionHandling(errors -> errors
                .authenticationEntryPoint((request, response, error) -> forbidden(response))
                .accessDeniedHandler((request, response, error) -> forbidden(response)))
            .authorizeHttpRequests(requests -> requests
                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                .requestMatchers(HttpMethod.GET, FRONTEND_PATHS).permitAll()
                .requestMatchers(HttpMethod.HEAD, FRONTEND_PATHS).permitAll()
                .requestMatchers(SWAGGER_PATHS).permitAll()
                .requestMatchers(HttpMethod.POST, AuthController.LOGIN_PATH, AuthController.REFRESH_PATH).permitAll()
                .requestMatchers(HttpMethod.GET, AuthController.ME_PATH).authenticated()
                .requestMatchers(HttpMethod.GET, ADMIN_PATH).hasRole(Role.ADMIN.name())
                .requestMatchers(HttpMethod.POST, EMPLOYEE_LOOKUP_PATH).hasRole(Role.ADMIN.name())
                .requestMatchers(ADMIN_PATH).hasAuthority(ADMIN_WRITE_AUTHORITY)
                .requestMatchers(HttpMethod.GET, DOCUMENT_PROFILE_PATH).hasRole(Role.ADMISSIONS.name())
                .requestMatchers(DOCUMENTS_PATH).hasAuthority(ADMISSIONS_WRITE_AUTHORITY)
                .requestMatchers(ADMISSIONS_CATALOG_PATH).hasRole(Role.ADMISSIONS.name())
                .requestMatchers(APPLICANT_PATHS).hasAnyRole(Role.APPLICANT.name(), Role.ADMISSIONS.name(), Role.ADMIN.name())
                .requestMatchers(HttpMethod.POST, CONTRACT_SIGN_PATH).hasAuthority(ACCOUNTANT_WRITE_AUTHORITY)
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
    AuthenticationManager authenticationManager(UserDetailsService accountDetails, PasswordEncoder passwords) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(accountDetails);
        provider.setPasswordEncoder(passwords);
        return new ProviderManager(provider);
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
