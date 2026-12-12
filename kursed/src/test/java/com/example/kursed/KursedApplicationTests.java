package com.example.kursed;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;

@Import(TestcontainersConfiguration.class)
@ActiveProfiles("dev")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class KursedApplicationTests {
    private static final String APPLICANT_ID = "d90a72ce-bf2c-5e0d-9fb9-836159aacf31";
    private static final String STUDENT_ACCOUNT_ID = "e2f609dc-a693-524e-90d5-630c3f027838";
    private static final String DEMO_PASSWORD = "KomKont-local-2026";
    private static final String STAFF_PASSWORD = "Test-password-42";

    private final HttpClient client = HttpClient.newHttpClient();

    @LocalServerPort
    private int port;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Test
    void loginRefreshAndRequestIdentityUseSeparateTokens() throws Exception {
        JsonNode tokens = login("demo.student", DEMO_PASSWORD, 200);
        String access = tokens.path("accessToken").asText();
        String refresh = tokens.path("refreshToken").asText();
        assertThat(tokenPart(access, 0).path("alg").asText()).isEqualTo("RS256");
        JsonNode accessClaims = tokenPart(access, 1);
        JsonNode refreshClaims = tokenPart(refresh, 1);
        assertThat(accessClaims.path("sub").asText()).isEqualTo(STUDENT_ACCOUNT_ID);
        assertThat(refreshClaims.path("sub").asText()).isEqualTo(STUDENT_ACCOUNT_ID);
        assertThat(accessClaims.path("exp").asLong() - accessClaims.path("iat").asLong()).isEqualTo(3600);
        assertThat(refreshClaims.path("exp").asLong() - refreshClaims.path("iat").asLong()).isEqualTo(30 * 86400);
        assertThat(send("GET", "/auth/me", access, null, 200).path("accountId").asText())
            .isEqualTo(STUDENT_ACCOUNT_ID);
        send("GET", "/auth/me", refresh, null, 401);
        send("POST", "/auth/refresh", null, json.writeValueAsString(Map.of("refreshToken", access)), 401);
        String renewed = send("POST", "/auth/refresh", null, json.writeValueAsString(Map.of("refreshToken", refresh)), 200)
            .path("accessToken").asText();
        assertThat(renewed).isNotEqualTo(access);
        send("GET", "/student/program", renewed, null, 200);
        send("GET", "/student/program", expiredToken("komkont-api"), null, 401);
        send("POST", "/auth/refresh", null,
            json.writeValueAsString(Map.of("refreshToken", expiredToken("komkont-refresh"))), 401);
        login("demo.student", "wrong-password", 401);
    }

    @Test
    void applicantAndStudentCanReadTheirOwnData() throws Exception {
        JsonNode docs = send("GET", "/v3/api-docs", null, null, 200);
        assertThat(docs.path("paths").has("/student/program")).isTrue();
        assertThat(docs.path("paths").path("/applicant/applicants/rating").path("get").has("requestBody")).isFalse();
        assertThat(docs.path("paths").path("/admin/employees/change/").has("patch")).isTrue();
        assertThat(docs.path("components").path("securitySchemes").path("bearerAuth").path("scheme").asText())
            .isEqualTo("bearer");
        JsonNode schemas = docs.path("components").path("schemas");
        assertThat(schemas.path("ApplicantCertificateRequest").path("properties").has("attestatNumber")).isTrue();
        assertThat(schemas.path("StudyCertificateResponse").path("properties").has("certificate")).isTrue();
        send("GET", "/applicant/applicants/rating?professionCode=09.03.04", null, null, 403);
        JsonNode rating = demo("GET", "/applicant/applicants/rating?professionCode=09.03.04", "applicant", null, 200);
        assertThat(rating.path("applicantsData").size()).isPositive();

        JsonNode profile = demo("GET", "/applicant/profile", "applicant", null, 200);
        assertThat(profile.path("passportSeries").asText()).isEqualTo("0120");
        assertThat(demo("GET", "/student/info", "student", null, 200).path("group").asText())
            .isEqualTo("ПИ-26-01");
        assertThat(demo("GET", "/student/program", "student", null, 200).path("studyDuration").asInt())
            .isEqualTo(4);
        assertThat(demo("GET", "/student/info?studentNumber=91520487", "student", null, 200).path("group").asText())
            .isEqualTo("ПИ-26-01");
        demo("GET", "/student/program", "applicant", null, 403);

        JsonNode certificate = demo("GET", "/student/documents/certificate", "student", null, 200);
        byte[] content = Base64.getDecoder().decode(certificate.path("certificate").path("content").asText());
        assertThat(new String(content, StandardCharsets.UTF_8)).contains("Справка об обучении", "ПИ-26-01");
    }

    @Test
    void paymentAndAccountantReportsReadPostgres() throws Exception {
        JsonNode payment = demo("GET", "/student/documents/payment", "student", null, 200);
        assertThat(payment.has("remainingToPay")).isTrue();
        JsonNode contract = demo("GET", "/accountant/documents/payment/48371625?directionCode=09.03.04",
            "accountant", null, 200);
        assertThat(contract.path("totalCost").asInt()).isEqualTo(720000);
        JsonNode students = demo("GET", "/accountant/report/allStudentsBySpeciality?specialityCode=09.03.04",
            "accountant", null, 200).path("student");
        assertThat(students.size()).isEqualTo(4);
        JsonNode debtors = demo("GET", "/accountant/report/debtStudents?specialityCode=09.03.04",
            "accountant", null, 200).path("debtor");
        for (JsonNode debtor : debtors) {
            assertThat(debtor.path("debt").decimalValue()).isPositive();
            assertThat(debtor.path("directionCode").asText()).isEqualTo("09.03.04");
        }
    }

    @Test
    void documentsAndPermissionsArePersisted() throws Exception {
        String suffix = String.format("%06d", ThreadLocalRandom.current().nextInt(1_000_000));
        String profile = """
            {
              "passportSeries":"9971","passportNumber":"%s","kemVidan":"Учебный отдел",
              "codePodrazdelenia":"000-001","dataVidachi":"2024-01-15",
              "name":"Алексей","surname":"Тестов","Gender":1,"snilsNumber":"99700%s",
              "pasportFile":{"filename":"test.txt","contentType":"text/plain","size":4,"content":"VGVzdA=="}
            }
            """.formatted(suffix, suffix);
        JsonNode credentials = demo("POST", "/applicant/documents/baseAdd", "admissions", profile, 201)
            .path("createRequest");
        String id = credentials.path("applicantId").asText();
        String applicantToken = login(credentials.path("login").asText(), credentials.path("password").asText(), 200)
            .path("accessToken").asText();
        demo("POST", "/applicant/documents/baseAdd", "admissions", profile, 409);
        demo("POST", "/applicant/documents/add/" + id, "admissions", """
            {"attestatNumber":"TEST-123"}
            """, 200);
        demo("PATCH", "/applicant/documents/edit/" + id, "admissions", """
            {"name":"Опечатка","snilsFile":{"filename":"bad.txt","contentType":"text/plain","size":9,"content":"VGVzdA=="}}
            """, 400);

        JsonNode saved = send("GET", "/applicant/profile", applicantToken, null, 200);
        assertThat(saved.path("name").asText()).isEqualTo("Алексей");
        assertThat(saved.path("attestatNumber").asText()).isEqualTo("TEST-123");
        assertThat(saved.path("passportFile").path("content").asText()).isEqualTo("VGVzdA==");

        String moveBody = json.writeValueAsString(Map.of("applicantId", id));
        send("POST", "/applicant/documents/changeStatus", applicantToken, moveBody, 403);
        String studentId = demo("POST", "/applicant/documents/changeStatus", "admissions", moveBody, 200)
            .path("studentId").asText();
        send("GET", "/student/info", applicantToken, null, 200);
        demo("POST", "/applicant/documents/changeStatus", "admissions", moveBody, 409);
        demo("DELETE", "/applicant/documents/deleteApplicant/" + id, "admissions", null, 409);
        demo("POST", "/applicant/documents/expel", "admissions",
            json.writeValueAsString(Map.of("studentId", studentId)), 200);
        send("GET", "/student/info", applicantToken, null, 403);

        JsonNode another = demo("POST", "/applicant/documents/baseAdd", "admissions",
            profile.replace("9971", "9972").replace("99700", "99701"), 201).path("createRequest");
        String anotherToken = login(another.path("login").asText(), another.path("password").asText(), 200)
            .path("accessToken").asText();
        demo("DELETE", "/applicant/documents/deleteApplicant/" + another.path("applicantId").asText(),
            "admissions", null, 200);
        send("GET", "/auth/me", anotherToken, null, 401);
    }


    @Test
    void multipleRolesKeepIndependentPermissionsAndCannotBeCleared() throws Exception {
        String login = "multi." + UUID.randomUUID();
        String id = demo("POST", "/admin/create/employee", "admin", """
            {"login":"%s","password":"%s","roles":[
              {"role":"ADMISSIONS","permission":"READ"},
              {"role":"ACCOUNTANT","permission":"READ_WRITE"}
            ]}
            """.formatted(login, STAFF_PASSWORD), 201).path("employeeId").asText();
        String employeePath = "/admin/employees/get";
        String rolePath = "/admin/employees/change/";
        String byLogin = json.writeValueAsString(Map.of("login", login));
        assertThat(demo("GET", employeePath, "admin", byLogin, 200).path("roles").size()).isEqualTo(2);
        request("GET", "/applicant/applicants/rating?professionCode=09.03.04", login, STAFF_PASSWORD, null, 200);
        request("GET", "/accountant/report/allStudentsBySpeciality", login, STAFF_PASSWORD, null, 200);
        request("PATCH", "/applicant/documents/edit/" + APPLICANT_ID, login, STAFF_PASSWORD,
            """
            {"placeOfBirth":"Запрещённое изменение"}
            """, 403);
        demo("PATCH", rolePath, "admin", """
            {"userData":{"userId":"%s"},"roles":[]}
            """.formatted(id), 400);
        demo("PATCH", rolePath, "admin", """
            {"userData":{"userId":"%s"},"roles":[{"role":"ADMISSIONS"},{"role":"ADMISSIONS"}]}
            """.formatted(id), 400);
        assertThat(demo("GET", employeePath, "admin", byLogin, 200).path("roles").size()).isEqualTo(2);
        demo("PATCH", rolePath, "admin", """
            {"userData":{"userId":"%s"},"roles":[{"role":"ACCOUNTANT","permission":"READ"}]}
            """.formatted(id), 200);
        request("GET", "/applicant/applicants/rating?professionCode=09.03.04", login, STAFF_PASSWORD, null, 403);
        request("GET", "/accountant/report/allStudentsBySpeciality", login, STAFF_PASSWORD, null, 200);
    }

    @Test
    void studentAccountCannotBeDuplicatedOrCreatedWithoutEnrollment() throws Exception {
        String prefix = "student." + UUID.randomUUID();
        demo("POST", "/admin/portalAccount/create", "admin", """
            {"applicantId":"%s","login":"%s","password":"%s","role":"STUDENT"}
            """.formatted(APPLICANT_ID, prefix, STAFF_PASSWORD), 409);
        demo("POST", "/admin/portalAccount/create", "admin", """
            {"applicantId":"%s","login":"%s","password":"%s","role":"STUDENT"}
            """.formatted("0b83536a-8737-5b9a-9539-8f8c9b1175c8", prefix, STAFF_PASSWORD), 404);
    }

    private JsonNode demo(String method, String path, String role, String body, int expected) throws Exception {
        return request(method, path, "demo." + role, DEMO_PASSWORD, body, expected);
    }

    private JsonNode request(String method, String path, String login, String password, String body, int expected)
            throws Exception {
        return send(method, path, login(login, password, 200).path("accessToken").asText(), body, expected);
    }

    private JsonNode login(String login, String password, int expected) throws Exception {
        return send("POST", "/auth/login", null, json.writeValueAsString(Map.of("login", login, "password", password)),
            expected);
    }

    private JsonNode tokenPart(String token, int index) throws Exception {
        return json.readTree(Base64.getUrlDecoder().decode(token.split("\\.")[index]));
    }

    private String expiredToken(String audience) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder().issuer("komkont").subject(STUDENT_ACCOUNT_ID)
            .audience(List.of(audience)).issuedAt(now.minusSeconds(7200)).expiresAt(now.minusSeconds(3600)).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(SignatureAlgorithm.RS256).build(), claims))
            .getTokenValue();
    }

    private JsonNode send(String method, String path, String token, String body, int expected) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
            .timeout(Duration.ofSeconds(5));
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        if (body != null || "DELETE".equals(method)) {
            request.header("Content-Type", "application/json");
        }
        request.method(method, body == null ? HttpRequest.BodyPublishers.noBody()
            : HttpRequest.BodyPublishers.ofString(body));
        HttpResponse<String> response = client.send(request.build(), HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).as("%s %s", method, path).isEqualTo(expected);
        return response.body().isEmpty() ? null : json.readTree(response.body());
    }
}
