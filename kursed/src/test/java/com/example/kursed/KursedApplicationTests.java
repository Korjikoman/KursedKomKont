package com.example.kursed;

import com.example.kursed.payment.dto.PaymentPeriodicity;
import com.example.kursed.payment.service.PaymentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Import(TestcontainersConfiguration.class)
@ActiveProfiles("dev")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class KursedApplicationTests {
    private static final String APPLICANT_ID = "d90a72ce-bf2c-5e0d-9fb9-836159aacf31";
    private static final String STUDENT_ACCOUNT_ID = "e2f609dc-a693-524e-90d5-630c3f027838";
    private static final String SOFTWARE_ENGINEERING = "1bb0078c-daae-5377-87a3-67bf4b0a62ba";
    private static final String APPLIED_INFORMATICS = "5e46b1ee-f77f-57fa-8b4d-d39d840851d6";
    private static final String ECONOMICS = "a4e3c17d-84c3-5064-b2fa-63fe8bed911e";
    private static final String APPLIED_INFORMATICS_GROUP = "0a0808ac-e529-564f-8231-e9038a376f69";
    private static final String PREVIOUS_YEAR_GROUP = "fddadb2f-098f-59e8-9b15-4dfe9ad23b25";
    private static final String DEV_PASSWORD = "Kedr7!Volna42#";
    private static final String STAFF_PASSWORD = "Sosna9!Reka47";

    private final HttpClient client = HttpClient.newHttpClient();

    @LocalServerPort
    private int port;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PaymentService payments;

    @Test
    void loginRefreshAndRequestIdentityUseSeparateTokens() throws Exception {
        JsonNode tokens = login("student", DEV_PASSWORD, 200);
        String access = tokens.path("accessToken").asText();
        String refresh = tokens.path("refreshToken").asText();
        assertThat(tokenPart(access, 0).path("alg").asText()).isEqualTo("RS256");
        JsonNode accessClaims = tokenPart(access, 1);
        JsonNode refreshClaims = tokenPart(refresh, 1);
        assertThat(accessClaims.path("sub").asText()).isEqualTo(STUDENT_ACCOUNT_ID);
        assertThat(refreshClaims.path("sub").asText()).isEqualTo(STUDENT_ACCOUNT_ID);
        assertThat(accessClaims.path("exp").asLong() - accessClaims.path("iat").asLong()).isEqualTo(3600);
        assertThat(refreshClaims.path("exp").asLong() - refreshClaims.path("iat").asLong()).isEqualTo(30 * 86400);
        JsonNode account = send("GET", "/auth/me", access, null, 200);
        assertThat(account.path("accountId").asText()).isEqualTo(STUDENT_ACCOUNT_ID);
        assertThat(account.path("roles").get(0).path("role").asText()).isEqualTo("STUDENT");
        send("GET", "/auth/me", refresh, null, 401);
        send("POST", "/auth/refresh", null, json.writeValueAsString(Map.of("refreshToken", access)), 401);
        String renewed = send("POST", "/auth/refresh", null, json.writeValueAsString(Map.of("refreshToken", refresh)), 200)
            .path("accessToken").asText();
        assertThat(renewed).isNotEqualTo(access);
        send("GET", "/student/program", renewed, null, 200);
        send("GET", "/student/program", expiredToken("komkont-api"), null, 401);
        send("POST", "/auth/refresh", null,
            json.writeValueAsString(Map.of("refreshToken", expiredToken("komkont-refresh"))), 401);
        login("student", "wrong-password", 401);
    }

    @Test
    void springServesTheFrontendBeforeLogin() throws Exception {
        assertThat(staticResource("/", "text/html")).contains("Вход в КомКонт", "/app.js", "/api.js", "/style.css");
        assertThat(staticResource("/api.js", "javascript")).contains("/auth/login", "/auth/me");
        assertThat(staticResource("/app.js", "javascript")).contains("KomKontApi");
        staticResource("/style.css", "text/css");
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
        JsonNode rating = asRole("GET", "/applicant/applicants/rating?professionCode=09.03.03", "applicant", null, 200);
        assertThat(rating.path("applicantsData").size()).isGreaterThanOrEqualTo(15);
        assertThat(findRow(rating.path("applicantsData"), "studentFullName", "Анна Сергеевна Лескова")).isEmpty();
        JsonNode seededProfile = asRole("GET", "/applicant/profile", "applicant.2026.01", null, 200);
        assertThat(seededProfile.path("rating").decimalValue()).isEqualByComparingTo("94");

        JsonNode profile = asRole("GET", "/applicant/profile", "applicant", null, 200);
        assertThat(profile.path("passportSeries").asText()).isEqualTo("0120");
        assertThat(asRole("GET", "/student/info", "student", null, 200).path("group").asText())
            .isEqualTo("ПИ-26-01");
        assertThat(asRole("GET", "/student/program", "student", null, 200).path("studyDuration").asInt())
            .isEqualTo(4);
        assertThat(asRole("GET", "/student/info?studentNumber=91520487", "student", null, 200).path("group").asText())
            .isEqualTo("ПИ-26-01");
        asRole("GET", "/student/program", "applicant", null, 403);

        JsonNode certificate = asRole("GET", "/student/documents/certificate", "student", null, 200);
        byte[] content = Base64.getDecoder().decode(certificate.path("certificate").path("content").asText());
        assertThat(new String(content, StandardCharsets.UTF_8))
            .contains("Справка об обучении", "@page",
                "<p class=\"student\">Анна Сергеевна Лескова</p>",
                "<dt>Направление</dt><dd>09.03.04 · Программная инженерия</dd>",
                "<dt>Учебная группа</dt><dd>ПИ-26-01</dd>",
                "<dt>Номер студенческого билета</dt><dd>48371625</dd>");
    }

    @Test
    void paymentAndAccountantReportsReadPostgres() throws Exception {
        JsonNode payment = asRole("GET", "/student/documents/payment", "student", null, 200);
        assertThat(payment.has("remainingToPay")).isTrue();
        JsonNode contract = asRole("GET", "/accountant/documents/payment/48371625?directionCode=09.03.04",
            "accountant", null, 200);
        assertThat(contract.path("totalCost").asInt()).isEqualTo(720000);
        JsonNode students = asRole("GET", "/accountant/report/allStudentsBySpeciality?specialityCode=09.03.04",
            "accountant", null, 200).path("student");
        assertThat(students.size()).isEqualTo(4);
        JsonNode report = asRole("GET", "/accountant/report/debtStudents?specialityCode=09.03.04",
            "accountant", null, 200);
        JsonNode debtors = report.path("debtor");
        assertThat(findRow(debtors, "studentSurname", "Лескова").orElseThrow().path("paymentPeriodicity").asText())
            .isEqualTo("MONTHLY");
        BigDecimal debtSum = BigDecimal.ZERO;
        BigDecimal remainingSum = BigDecimal.ZERO;
        for (JsonNode debtor : debtors) {
            BigDecimal remaining = debtor.path("remainingToPay").decimalValue();
            assertThat(remaining).isPositive();
            if (debtor.path("debt").isNumber()) {
                BigDecimal debt = debtor.path("debt").decimalValue();
                assertThat(debt).isNotNegative().isLessThanOrEqualTo(remaining);
                debtSum = debtSum.add(debt);
            }
            assertThat(debtor.path("directionCode").asText()).isEqualTo("09.03.04");
            remainingSum = remainingSum.add(remaining);
        }
        assertThat(report.path("totalDebt").decimalValue()).isEqualByComparingTo(debtSum);
        assertThat(report.path("totalRemainingToPay").decimalValue()).isEqualByComparingTo(remainingSum);
    }

    @Test
    @Transactional
    void agreedPeriodicityAccruesOnlyDueInstallmentsAndDeductsPayments() {
        UUID studentId = UUID.fromString("19f03b95-4440-5ea0-a6b4-61c91888876e");
        UUID contractId = jdbc.queryForObject("SELECT contract_id FROM public.contract WHERE student_id = ?",
            UUID.class, studentId);
        jdbc.update("""
            UPDATE public.contract SET amount = 480000,
                conclusion_date = (CURRENT_DATE - interval '13 months')::date,
                start_date = (CURRENT_DATE - interval '13 months')::date,
                end_date = (CURRENT_DATE - interval '13 months' + interval '4 years')::date
            WHERE contract_id = ?
            """, contractId);
        jdbc.update("DELETE FROM public.payment WHERE contract_id = ?", contractId);
        jdbc.update("""
            INSERT INTO public.payment (contract_id, payment_date, amount, payment_status, payment_method)
            VALUES (?, CURRENT_DATE, 10000, 'PAID', 'BANK_TRANSFER')
            """, contractId);
        Map<PaymentPeriodicity, String> expected = Map.of(
            PaymentPeriodicity.MONTHLY, "130000", PaymentPeriodicity.SEMESTER, "170000",
            PaymentPeriodicity.YEARLY, "230000", PaymentPeriodicity.FULL_TERM, "470000");
        for (var entry : expected.entrySet()) {
            jdbc.update("UPDATE public.contract SET payment_periodicity = ?::public.payment_periodicity WHERE contract_id = ?",
                entry.getKey().name(), contractId);
            var balance = payments.getBalances(List.of(studentId)).get(studentId);
            assertThat(balance.paymentPeriodicity()).isEqualTo(entry.getKey());
            assertThat(balance.remaining()).isEqualByComparingTo("470000");
            assertThat(balance.debt()).isEqualByComparingTo(entry.getValue());
        }
    }

    @Test
    void documentsAndPermissionsArePersisted() throws Exception {
        String suffix = String.format("%06d", ThreadLocalRandom.current().nextInt(1_000_000));
        String profile = """
            {
              "passportSeries":"9971","passportNumber":"%s","kemVidan":"Учебный отдел",
              "codePodrazdelenia":"000-001","dataVidachi":"2024-01-15",
              "name":"Алексей","surname":"Тестов","patronymic":"Петрович","Gender":1,"snilsNumber":"99700%s",
              "programPriorities":["%s","%s","%s"],
              "examResults":[
                {"examType":"Математика","score":85,"examYear":2026},
                {"examType":"Русский язык","score":92,"examYear":2026},
                {"examType":"Математика","score":100,"examYear":2025}
              ],
              "pasportFile":{"filename":"test.txt","contentType":"text/plain","size":4,"content":"VGVzdA=="}
            }
            """.formatted(suffix, suffix, SOFTWARE_ENGINEERING, APPLIED_INFORMATICS, ECONOMICS);
        assertThat(asRole("GET", "/admissions/programs", "admissions", null, 200).size()).isEqualTo(3);
        assertThat(asRole("GET", "/admissions/exam-subjects", "admissions", null, 200).toString())
            .contains("Математика", "Русский язык", "Физика");
        asRole("POST", "/applicant/documents/baseAdd", "admissions",
            profile.replace(ECONOMICS, APPLIED_INFORMATICS), 400);
        JsonNode credentials = asRole("POST", "/applicant/documents/baseAdd", "admissions", profile, 201)
            .path("createRequest");
        String id = credentials.path("applicantId").asText();
        String applicantToken = login(credentials.path("login").asText(), credentials.path("password").asText(), 200)
            .path("accessToken").asText();
        send("GET", "/admissions/students", applicantToken, null, 403);
        assertThat(scoreInApplicantRating("Алексей Петрович Тестов")).isEqualTo(177);
        assertThat(send("GET", "/applicant/profile", applicantToken, null, 200).path("rating").decimalValue())
            .isEqualByComparingTo("92.33");
        String prioritiesPath = "/admissions/applicants/" + id + "/priorities";
        JsonNode priorities = asRole("GET", prioritiesPath, "admissions", null, 200);
        assertThat(priorities.size()).isEqualTo(3);
        assertThat(priorities.get(0).path("program").path("programId").asText()).isEqualTo(SOFTWARE_ENGINEERING);
        assertThat(priorities.get(1).path("priority").asInt()).isEqualTo(2);
        send("GET", prioritiesPath, applicantToken, null, 403);
        String searchPath = "/admissions/applicants/search";
        assertApplicantSearch(searchPath, Map.of("name", "АЛЕК", "surname", "тест", "patronymic", "петро"), id);
        assertApplicantSearch(searchPath, Map.of("passportSeries", "9971", "passportNumber", suffix), id);
        assertApplicantSearch(searchPath, Map.of("snilsNumber", "997-00" + suffix), id);
        asRole("POST", searchPath, "admissions", "{}", 400);
        send("POST", searchPath, applicantToken, """
            {"surname":"Тестов"}
            """, 403);
        JsonNode applicantAccount = send("GET", "/auth/me", applicantToken, null, 200);
        assertThat(applicantAccount.path("roles").get(0).path("role").asText())
            .isEqualTo("APPLICANT");
        JsonNode duplicate = asRole("POST", "/applicant/documents/baseAdd", "admissions", profile, 409);
        assertThat(duplicate.path("existingApplicantId").asText()).isEqualTo(id);
        JsonNode duplicateSnils = asRole("POST", "/applicant/documents/baseAdd", "admissions",
            profile.replace("\"passportSeries\":\"9971\"", "\"passportSeries\":\"9972\""), 409);
        assertThat(duplicateSnils.path("error").asText()).contains("СНИЛС").doesNotContain("паспорт");
        assertThat(duplicateSnils.path("existingApplicantId").asText()).isEqualTo(id);
        JsonNode duplicatePassport = asRole("POST", "/applicant/documents/baseAdd", "admissions",
            profile.replace("99700" + suffix, "99701" + suffix), 409);
        assertThat(duplicatePassport.path("error").asText()).contains("паспорт").doesNotContain("СНИЛС");
        assertThat(duplicatePassport.path("existingApplicantId").asText()).isEqualTo(id);
        String editProfile = "/applicant/documents/profile/" + id;
        send("GET", editProfile, applicantToken, null, 403);
        send("POST", "/applicant/documents/add/" + id, applicantToken, """
            {"attestatNumber":"FORBIDDEN"}
            """, 403);
        send("PATCH", "/applicant/documents/edit/" + id, applicantToken, """
            {"name":"Недоступное изменение"}
            """, 403);
        asRole("POST", "/applicant/documents/add/" + id, "admissions", """
            {"attestatNumber":"TEST-123","attestatUploadDate":"2024-06-10"}
            """, 200);
        JsonNode original = asRole("GET", editProfile, "admissions", null, 200);
        assertThat(original.path("profile").path("name").asText()).isEqualTo("Алексей");
        assertThat(original.path("profile").path("passportSeries").asText()).isEqualTo("9971");
        assertThat(original.path("attestatUploadDate").asText()).isEqualTo("2024-06-10");
        assertThat(original.path("documentNames").path("PASSPORT").asText()).isEqualTo("test.txt");
        assertThat(original.path("examResults").size()).isEqualTo(3);
        String editPath = "/applicant/documents/edit/" + id;
        asRole("PATCH", editPath, "admissions", """
            {"examResults":[{"examType":"Математика","score":101,"examYear":2026}]}
            """, 400);
        assertThat(scoreInApplicantRating("Алексей Петрович Тестов")).isEqualTo(177);
        asRole("PATCH", editPath, "admissions", """
            {"examResults":[{"examType":"Математика","score":0,"examYear":2026},
                            {"examType":"Информатика","score":100,"examYear":2026}]}
            """, 200);
        assertThat(scoreInApplicantRating("Алексей Петрович Тестов")).isEqualTo(100);
        assertThat(send("GET", "/applicant/profile", applicantToken, null, 200).path("rating").decimalValue())
            .isEqualByComparingTo("50");
        JsonNode updatedExamResults = asRole("GET", editProfile, "admissions", null, 200).path("examResults");
        asRole("PATCH", "/applicant/documents/edit/" + id, "admissions", """
            {"name":"Опечатка","snilsFile":{"filename":"bad.txt","contentType":"text/plain","size":9,"content":"VGVzdA=="}}
            """, 400);

        JsonNode saved = send("GET", "/applicant/profile", applicantToken, null, 200);
        assertThat(saved.path("name").asText()).isEqualTo("Алексей");
        assertThat(saved.path("attestatNumber").asText()).isEqualTo("TEST-123");
        assertThat(saved.path("passportFile").path("content").asText()).isEqualTo("VGVzdA==");
        asRole("PATCH", "/applicant/documents/edit/" + id, "admissions", """
            {"placeOfBirth":"Красноярск"}
            """, 200);
        JsonNode edited = asRole("GET", editProfile, "admissions", null, 200);
        assertThat(edited.path("profile").path("placeOfBirth").asText()).isEqualTo("Красноярск");
        assertThat(edited.path("profile").path("name").asText()).isEqualTo("Алексей");
        assertThat(edited.path("examResults")).isEqualTo(updatedExamResults);
        ObjectNode fullProfile = (ObjectNode) json.readTree(profile);
        fullProfile.remove("examResults");
        asRole("PUT", editPath, "admissions", json.writeValueAsString(fullProfile), 200);
        assertThat(asRole("GET", editProfile, "admissions", null, 200).path("examResults")).isEqualTo(updatedExamResults);
        assertThat(scoreInApplicantRating("Алексей Петрович Тестов")).isEqualTo(100);

        String groupsPath = "/admissions/applicants/" + id + "/enrollment-groups";
        send("GET", groupsPath, applicantToken, null, 403);
        JsonNode groups = asRole("GET", groupsPath, "admissions", null, 200);
        assertThat(groups.size()).isEqualTo(3);
        assertThat(findRow(groups, "programId", APPLIED_INFORMATICS).orElseThrow().path("groupId").asText())
            .isEqualTo(APPLIED_INFORMATICS_GROUP);
        assertThat(findRow(groups, "groupId", PREVIOUS_YEAR_GROUP)).isEmpty();
        asRole("POST", "/applicant/documents/changeStatus", "admissions",
            json.writeValueAsString(Map.of("applicantId", id, "programId", UUID.randomUUID().toString(),
                "groupId", APPLIED_INFORMATICS_GROUP)), 400);
        asRole("POST", "/applicant/documents/changeStatus", "admissions",
            json.writeValueAsString(Map.of("applicantId", id, "programId", APPLIED_INFORMATICS)), 400);
        asRole("POST", "/applicant/documents/changeStatus", "admissions",
            json.writeValueAsString(Map.of("applicantId", id, "programId", SOFTWARE_ENGINEERING,
                "groupId", APPLIED_INFORMATICS_GROUP)), 400);
        asRole("POST", "/applicant/documents/changeStatus", "admissions",
            json.writeValueAsString(Map.of("applicantId", id, "programId", SOFTWARE_ENGINEERING,
                "groupId", PREVIOUS_YEAR_GROUP)), 400);
        send("GET", "/student/info", applicantToken, null, 403);
        String moveBody = json.writeValueAsString(Map.of("applicantId", id, "programId", APPLIED_INFORMATICS,
            "groupId", APPLIED_INFORMATICS_GROUP));
        send("POST", "/applicant/documents/changeStatus", applicantToken, moveBody, 403);
        JsonNode enrollment = asRole("POST", "/applicant/documents/changeStatus", "admissions", moveBody, 200);
        String studentId = enrollment.path("studentId").asText();
        String recordBookNumber = enrollment.path("recordBookNumber").asText();
        assertThat(recordBookNumber).matches("[0-9]{8}").isNotEqualTo("48371625");
        assertThat(enrollment.path("group").asText()).isEqualTo("ПИН-26-01");
        assertThat(findRow(applicantRating(), "studentFullName", "Алексей Петрович Тестов")).isEmpty();
        JsonNode studentList = asRole("GET", "/admissions/students", "admissions", null, 200);
        JsonNode studentRow = findRow(studentList, "studentId", studentId).orElseThrow();
        assertThat(studentRow.path("recordBookNumber").asText()).isEqualTo(recordBookNumber);
        assertThat(studentRow.path("programName").asText()).isEqualTo("Прикладная информатика");
        assertThat(studentRow.path("group").asText()).isEqualTo("ПИН-26-01");
        assertThat(findRow(studentList, "recordBookNumber", "48371625").orElseThrow().path("programName").asText())
            .isEqualTo("Программная инженерия");
        String accountantStudentsPath = "/accountant/report/allStudentsBySpeciality";
        JsonNode accountantStudents = asRole("GET", accountantStudentsPath, "accountant", null, 200).path("student");
        assertThat(findRow(accountantStudents, "studentId", studentId)).isPresent();
        assertAutomaticContract(studentId, applicantToken);
        JsonNode enrolledApplicant = asRole("POST", searchPath, "admissions",
            json.writeValueAsString(Map.of("passportSeries", "9971", "passportNumber", suffix)), 200)
            .path("applicants").get(0);
        assertThat(enrolledApplicant.path("recordBookNumber").asText()).isEqualTo(recordBookNumber);
        String sharedAccountId = applicantAccount.path("accountId").asText();
        jdbc.update("INSERT INTO public.user_role (account_id, role_name, permission) VALUES (?, 'ADMISSIONS', 'READ')",
            UUID.fromString(sharedAccountId));
        asRole("DELETE", "/admin/employees/" + sharedAccountId, "admin", null, 204);
        send("GET", "/admissions/students", applicantToken, null, 403);
        JsonNode study = send("GET", "/student/info", applicantToken, null, 200);
        assertThat(study.path("Napravlenie").asText()).isEqualTo("09.03.03");
        assertThat(study.path("group").asText()).isEqualTo("ПИН-26-01");
        assertThat(send("GET", "/student/program", applicantToken, null, 200).path("programName").asText())
            .isEqualTo("Прикладная информатика");
        JsonNode issued = send("GET", "/student/documents/certificate", applicantToken, null, 200);
        byte[] issuedHtml = Base64.getDecoder().decode(issued.path("certificate").path("content").asText());
        assertThat(new String(issuedHtml, StandardCharsets.UTF_8))
            .contains("09.03.03 · Прикладная информатика", "ПИН-26-01", recordBookNumber);
        asRole("POST", "/applicant/documents/changeStatus", "admissions", moveBody, 409);
        asRole("DELETE", "/applicant/documents/deleteApplicant/" + id, "admissions", null, 409);
        asRole("POST", "/applicant/documents/expel", "admissions",
            json.writeValueAsString(Map.of("studentId", studentId)), 200);
        send("GET", "/student/info", applicantToken, null, 403);
        assertThat(findRow(asRole("GET", "/admissions/students", "admissions", null, 200), "studentId", studentId)).isEmpty();
        assertThat(findRow(asRole("GET", accountantStudentsPath, "accountant", null, 200).path("student"), "studentId", studentId))
            .isEmpty();
        JsonNode withContract = asRole("GET", "/accountant/report/studentsByContract?hasContract=true",
            "accountant", null, 200).path("student");
        assertThat(findRow(withContract, "studentId", studentId)).isEmpty();
        JsonNode activeDebtors = asRole("GET", "/accountant/report/debtStudents?specialityCode=09.03.03",
            "accountant", null, 200).path("debtor");
        assertThat(findRow(activeDebtors, "studentSurname", "Тестов")).isEmpty();
        asRole("GET", "/accountant/documents/payment/" + studentId, "accountant", null, 200);

        JsonNode another = asRole("POST", "/applicant/documents/baseAdd", "admissions",
            json.writeValueAsString(fullProfile).replace("9971", "9972").replace("99700", "99701"), 201).path("createRequest");
        String anotherId = another.path("applicantId").asText();
        JsonNode applicantsByDirection = asRole("POST", searchPath, "admissions", """
            {"directionCode":"09.03.04"}
            """, 200).path("applicants");
        assertThat(findRow(applicantsByDirection, "applicantId", anotherId)).isPresent();
        assertThat(findRow(applicantsByDirection, "applicantId", id)).isEmpty();
        assertThat(findRow(applicantRating(), "studentFullName", "Алексей Петрович Тестов")).isEmpty();
        String anotherToken = login(another.path("login").asText(), another.path("password").asText(), 200)
            .path("accessToken").asText();
        asRole("PATCH", "/applicant/documents/edit/" + anotherId, "admissions", """
            {"examResults":[{"examType":"Математика","score":74,"examYear":2026}]}
            """, 200);
        assertThat(scoreInApplicantRating("Алексей Петрович Тестов")).isEqualTo(74);
        asRole("DELETE", "/applicant/documents/deleteApplicant/" + anotherId, "admissions", null, 200);
        JsonNode afterDeletion = asRole("POST", searchPath, "admissions", """
            {"surname":"Тестов","directionCode":"09.03.04"}
            """, 200).path("applicants");
        assertThat(afterDeletion.size()).isZero();
        assertThat(findRow(applicantRating(), "studentFullName", "Алексей Петрович Тестов")).isEmpty();
        send("GET", "/auth/me", anotherToken, null, 401);
    }


    @Test
    void multipleRolesKeepIndependentPermissionsAndCannotBeCleared() throws Exception {
        String login = "multi." + UUID.randomUUID();
        String id = asRole("POST", "/admin/create/employee", "admin", """
            {"login":"%s","password":"%s","roles":[
              {"role":"ADMISSIONS","permission":"READ"},
              {"role":"ACCOUNTANT","permission":"READ_WRITE"}
            ]}
            """.formatted(login, STAFF_PASSWORD), 201).path("employeeId").asText();
        String employeePath = "/admin/employees/get";
        String rolePath = "/admin/employees/change/";
        String byLogin = json.writeValueAsString(Map.of("login", login));
        assertThat(asRole("GET", employeePath, "admin", byLogin, 200).path("roles").size()).isEqualTo(2);
        assertThat(asRole("POST", employeePath, "admin", byLogin, 200).path("employeeId").asText()).isEqualTo(id);
        request("GET", "/applicant/applicants/rating?professionCode=09.03.04", login, STAFF_PASSWORD, null, 200);
        request("GET", "/admissions/students", login, STAFF_PASSWORD, null, 200);
        request("GET", "/accountant/report/allStudentsBySpeciality", login, STAFF_PASSWORD, null, 200);
        request("PATCH", "/applicant/documents/edit/" + APPLICANT_ID, login, STAFF_PASSWORD,
            """
            {"placeOfBirth":"Запрещённое изменение"}
            """, 403);
        asRole("PATCH", rolePath, "admin", """
            {"userData":{"userId":"%s"},"roles":[]}
            """.formatted(id), 400);
        asRole("PATCH", rolePath, "admin", """
            {"userData":{"userId":"%s"},"roles":[{"role":"ADMISSIONS"},{"role":"ADMISSIONS"}]}
            """.formatted(id), 400);
        assertThat(asRole("GET", employeePath, "admin", byLogin, 200).path("roles").size()).isEqualTo(2);
        asRole("PATCH", rolePath, "admin", """
            {"userData":{"userId":"%s"},"roles":[{"role":"ACCOUNTANT","permission":"READ"}]}
            """.formatted(id), 200);
        request("GET", "/applicant/applicants/rating?professionCode=09.03.04", login, STAFF_PASSWORD, null, 403);
        request("GET", "/accountant/report/allStudentsBySpeciality", login, STAFF_PASSWORD, null, 200);
        request("POST", "/accountant/documents/payment/19f03b95-4440-5ea0-a6b4-61c91888876e",
            login, STAFF_PASSWORD, null, 403);
    }

    @Test
    void adminCanUpdateCredentialsAndDeleteEmployeeById() throws Exception {
        String originalLogin = "employee." + UUID.randomUUID();
        String newLogin = "renamed." + UUID.randomUUID();
        String newPassword = "Ozero7!Vesna64";
        JsonNode created = asRole("POST", "/admin/create/employee", "admin", """
            {"login":"%s","password":"%s","roles":[{"role":"ADMIN","permission":"READ"}]}
            """.formatted(originalLogin, STAFF_PASSWORD), 201);
        String id = created.path("employeeId").asText();
        String employeePath = "/admin/employees/" + id;
        String credentialsPath = employeePath + "/credentials";
        JsonNode tokens = login(originalLogin, STAFF_PASSWORD, 200);
        String access = tokens.path("accessToken").asText();
        String loginChange = json.writeValueAsString(Map.of("login", newLogin));

        send("PATCH", credentialsPath, access, loginChange, 403);
        send("DELETE", employeePath, access, null, 403);
        asRole("PATCH", credentialsPath, "admin", "{}", 400);
        asRole("PATCH", credentialsPath, "admin", """
            {"login":"admin","password":"%s"}
            """.formatted(newPassword), 409);
        login(originalLogin, STAFF_PASSWORD, 200);
        login(originalLogin, newPassword, 401);

        JsonNode renamed = asRole("PATCH", credentialsPath, "admin", loginChange, 200);
        assertThat(renamed.path("login").asText()).isEqualTo(newLogin);
        login(originalLogin, STAFF_PASSWORD, 401);
        login(newLogin, STAFF_PASSWORD, 200);
        JsonNode updated = asRole("PATCH", credentialsPath, "admin",
            json.writeValueAsString(Map.of("password", newPassword)), 200);
        assertThat(updated).isEqualTo(renamed);
        assertThat(updated.has("password")).isFalse();
        assertThat(updated.has("passwordHash")).isFalse();
        login(newLogin, STAFF_PASSWORD, 401);
        login(newLogin, newPassword, 200);

        asRole("DELETE", "/admin/employees/" + STUDENT_ACCOUNT_ID, "admin", null, 404);
        asRole("DELETE", employeePath, "admin", null, 204);
        asRole("DELETE", employeePath, "admin", null, 404);
        asRole("POST", "/admin/employees/get", "admin", json.writeValueAsString(Map.of("userId", id)), 404);
        login(newLogin, newPassword, 401);
        send("GET", "/auth/me", access, null, 401);
        send("POST", "/auth/refresh", null,
            json.writeValueAsString(Map.of("refreshToken", tokens.path("refreshToken").asText())), 401);
    }

    @Test
    void studentAccountCannotBeDuplicatedOrCreatedWithoutEnrollment() throws Exception {
        String prefix = "student." + UUID.randomUUID();
        asRole("POST", "/admin/portalAccount/create", "admin", """
            {"applicantId":"%s","login":"%s","password":"%s","role":"STUDENT"}
            """.formatted(APPLICANT_ID, prefix, STAFF_PASSWORD), 409);
        asRole("POST", "/admin/portalAccount/create", "admin", """
            {"applicantId":"%s","login":"%s","password":"%s","role":"STUDENT"}
            """.formatted("0b83536a-8737-5b9a-9539-8f8c9b1175c8", prefix, STAFF_PASSWORD), 404);
    }

    private JsonNode asRole(String method, String path, String role, String body, int expected) throws Exception {
        return request(method, path, role, DEV_PASSWORD, body, expected);
    }

    private void assertAutomaticContract(String studentId, String applicantToken) throws Exception {
        String reportPath = "/accountant/report/studentsByContract?hasContract=";
        String contractPath = "/accountant/documents/payment/" + studentId;
        String accountantToken = login("accountant", DEV_PASSWORD, 200).path("accessToken").asText();
        assertThat(findRow(send("GET", reportPath + "false", accountantToken, null, 200).path("student"), "studentId", studentId))
            .isPresent();
        send("POST", contractPath, applicantToken, null, 403);
        send("POST", contractPath, accountantToken, "{}", 400);

        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + contractPath))
            .timeout(Duration.ofSeconds(5)).header("Authorization", "Bearer " + accountantToken)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString("""
                {"paymentPeriodicity":"SEMESTER"}
                """)).build();
        var first = client.sendAsync(request, HttpResponse.BodyHandlers.ofString());
        var second = client.sendAsync(request, HttpResponse.BodyHandlers.ofString());
        var responses = List.of(first.join(), second.join());
        assertThat(responses.stream().map(HttpResponse::statusCode).toList()).containsExactlyInAnyOrder(201, 409);

        JsonNode contract = json.readTree(responses.stream().filter(response -> response.statusCode() == 201)
            .findFirst().orElseThrow().body());
        assertThat(contract.path("totalCost").decimalValue()).isEqualByComparingTo("680000");
        assertThat(contract.path("paymentPeriodicity").asText()).isEqualTo("SEMESTER");
        LocalDate start = LocalDate.parse(contract.path("startDate").asText());
        assertThat(contract.path("endDate").asText()).isEqualTo(start.plusYears(4).toString());
        assertThat(findRow(send("GET", reportPath + "false", accountantToken, null, 200).path("student"), "studentId", studentId))
            .isEmpty();
        assertThat(findRow(send("GET", reportPath + "true", accountantToken, null, 200).path("student"), "studentId", studentId))
            .isPresent();
        assertThat(send("GET", "/student/documents/payment", applicantToken, null, 200)
            .path("remainingToPay").decimalValue()).isEqualByComparingTo("680000");
        JsonNode debtors = send("GET", "/accountant/report/debtStudents?specialityCode=09.03.03",
            accountantToken, null, 200).path("debtor");
        JsonNode unpaid = findRow(debtors, "studentSurname", "Тестов").orElseThrow();
        assertThat(unpaid.path("remainingToPay").decimalValue()).isEqualByComparingTo("680000");
        assertThat(unpaid.path("debt").decimalValue()).isEqualByComparingTo("85000");
        assertThat(unpaid.path("paymentPeriodicity").asText()).isEqualTo("SEMESTER");
        assertThatThrownBy(() -> jdbc.update("""
            INSERT INTO public.contract (
                student_id, educational_program_id, order_id, contract_number, conclusion_date, amount, start_date, end_date
            )
            SELECT student_id, educational_program_id, order_id, contract_number, conclusion_date, amount, start_date, end_date
            FROM public.contract WHERE student_id = ?
            """, UUID.fromString(studentId))).isInstanceOf(DuplicateKeyException.class);
    }

    private void assertApplicantSearch(String path, Map<String, String> filter, String applicantId) throws Exception {
        JsonNode found = asRole("POST", path, "admissions", json.writeValueAsString(filter), 200).path("applicants");
        assertThat(found.size()).isEqualTo(1);
        assertThat(found.get(0).path("applicantId").asText()).isEqualTo(applicantId);
    }

    private int scoreInApplicantRating(String name) throws Exception {
        return findRow(applicantRating(), "studentFullName", name).orElseThrow().path("totalScore").asInt();
    }

    private JsonNode applicantRating() throws Exception {
        return asRole("GET", "/applicant/applicants/rating?professionCode=09.03.04", "admissions", null, 200)
            .path("applicantsData");
    }

    private Optional<JsonNode> findRow(JsonNode rows, String field, String value) {
        for (JsonNode row : rows) {
            if (value.equals(row.path(field).asText())) {
                return Optional.of(row);
            }
        }
        return Optional.empty();
    }

    private String staticResource(String path, String contentType) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path)).GET().build();
        var response = client.send(request, HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).as(path).isEqualTo(200);
        assertThat(response.headers().firstValue("Content-Type").orElse("")).contains(contentType);
        return response.body();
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
