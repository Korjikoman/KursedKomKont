package com.example.kursed;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;

@Import(TestcontainersConfiguration.class)
@ActiveProfiles("dev")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class KursedApplicationTests {
    private static final String APPLICANT_ID = "d90a72ce-bf2c-5e0d-9fb9-836159aacf31";
    private static final String OTHER_APPLICANT_ID = "0b0d94f3-bd8d-5b72-9810-b814f1f42ac3";
    private static final String STUDENT_ID = "19f03b95-4440-5ea0-a6b4-61c91888876e";
    private static final String OTHER_STUDENT_ID = "0d588b55-cf01-5c1a-858e-71305802ac9b";
    private static final String DEMO_PASSWORD = "KomKont-local-2026";
    private static final String STAFF_PASSWORD = "Test-password-42";

    private final HttpClient client = HttpClient.newHttpClient();

    @LocalServerPort
    private int port;

    @Autowired
    private ObjectMapper json;

    @Test
    void applicantAndStudentCanReadTheirOwnData() throws Exception {
        JsonNode docs = request("GET", "/v3/api-docs", null, null, null, 200);
        assertThat(docs.path("paths").has("/student/{studentId}/program")).isTrue();
        assertThat(docs.path("paths").path("/applicants/rating").path("get").has("requestBody")).isFalse();
        JsonNode employeeRoleOperations = docs.path("paths").path("/admin/employees/{employeeId}/role");
        assertThat(employeeRoleOperations.has("post")).isFalse();
        assertThat(employeeRoleOperations.has("delete")).isFalse();
        assertThat(employeeRoleOperations.has("patch")).isTrue();
        JsonNode schemas = docs.path("components").path("schemas");
        assertThat(schemas.path("ApplicantCertificateRequest").path("properties").has("attestatNumber")).isTrue();
        assertThat(schemas.path("StudyCertificateResponse").path("properties").has("certificate")).isTrue();
        request("GET", "/applicants/rating?professionCode=09.03.04", null, null, null, 403);
        JsonNode rating = demo("GET", "/applicants/rating?professionCode=09.03.04", "applicant", null, 200);
        assertThat(rating.path("applicantsData").size()).isPositive();

        JsonNode profile = demo("GET", "/applicant/" + APPLICANT_ID + "/profile", "applicant", null, 200);
        assertThat(profile.path("passportSeries").asText()).isEqualTo("0120");
        demo("GET", "/applicant/" + OTHER_APPLICANT_ID + "/profile", "applicant", null, 403);
        assertThat(demo("GET", "/student/info/48371625", "student", null, 200).path("group").asText())
            .isEqualTo("ПИ-26-01");
        assertThat(demo("GET", "/student/48371625/program", "student", null, 200).path("studyDuration").asInt())
            .isEqualTo(4);
        demo("GET", "/student/" + OTHER_STUDENT_ID + "/program", "student", null, 403);
        demo("GET", "/student/" + STUDENT_ID + "/program", "student", null, 200);
        demo("GET", "/student/" + APPLICANT_ID + "/program", "student", null, 404);
        request("GET", "/student/" + STUDENT_ID + "/program", "demo.student", "wrong-password", null, 403);

        JsonNode certificate = demo("GET", "/student/48371625/documents/certificate", "student", null, 200);
        byte[] content = Base64.getDecoder().decode(certificate.path("certificate").path("content").asText());
        assertThat(new String(content, StandardCharsets.UTF_8)).contains("Справка об обучении", "ПИ-26-01");
    }

    @Test
    void paymentAndAccountantReportsReadPostgres() throws Exception {
        JsonNode payment = demo("GET", "/student/48371625/documents/payment", "student", null, 200);
        assertThat(payment.has("remainingToPay")).isTrue();
        JsonNode contract = demo("GET", "/accountant/documents/payment/48371625?directionCode=09.03.04",
            "accountant", null, 200);
        assertThat(contract.path("totalCost").asInt()).isEqualTo(720000);
        JsonNode students = demo("GET", "/booker/report/allStudentsBySpeciality?specialityCode=09.03.04",
            "accountant", null, 200);
        assertThat(students.size()).isEqualTo(4);
        JsonNode debtors = demo("GET", "/accountant/report/debtStudents?specialityCode=09.03.04",
            "accountant", null, 200);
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
        String id = demo("POST", "/applicant/documents/baseAdd", "admissions", profile, 201)
            .path("applicantId").asText();
        String path = "/applicant/" + id + "/profile";
        demo("POST", "/applicant/documents/baseAdd", "admissions", profile, 409);
        demo("POST", "/applicant/documents/add/" + id, "admissions", """
            {"attestatNumber":"TEST-123"}
            """, 200);
        demo("PATCH", "/applicant/documents/edit/" + id, "admissions", """
            {"name":"Опечатка","snilsFile":{"filename":"bad.txt","contentType":"text/plain","size":9,"content":"VGVzdA=="}}
            """, 400);

        JsonNode saved = demo("GET", path, "admissions", null, 200);
        assertThat(saved.path("name").asText()).isEqualTo("Алексей");
        assertThat(saved.path("attestatNumber").asText()).isEqualTo("TEST-123");
        assertThat(saved.path("passportFile").path("content").asText()).isEqualTo("VGVzdA==");

        String login = "regression." + UUID.randomUUID();
        demo("POST", "/admin/employees", "admin", """
            {"login":"%s","password":"%s"}
            """.formatted(login, STAFF_PASSWORD), 400);
        String employee = demo("POST", "/admin/employees", "admin", """
            {"login":"%s","password":"%s","role":"ADMISSIONS","permission":"READ"}
            """.formatted(login, STAFF_PASSWORD), 201).path("employeeId").asText();
        request("GET", path, login, STAFF_PASSWORD, null, 200);
        request("PATCH", "/applicant/documents/edit/" + id, login, STAFF_PASSWORD, """
            {"placeOfBirth":"Примерск"}
            """, 403);
        String rolePath = "/admin/employees/" + employee + "/role";
        demo("PATCH", rolePath, "admin", """
            {"role":null}
            """, 400);
        JsonNode changed = demo("PATCH", rolePath, "admin", """
            {"role":"ACCOUNTANT"}
            """, 200);
        assertThat(changed.path("roles").get(0).path("role").asText()).isEqualTo("ACCOUNTANT");
        assertThat(changed.path("roles").get(0).path("permission").asText()).isEqualTo("READ");
        request("GET", path, login, STAFF_PASSWORD, null, 403);
        request("GET", "/accountant/report/allStudentsBySpeciality", login, STAFF_PASSWORD, null, 200);

        String portalLogin = "applicant." + UUID.randomUUID();
        demo("POST", "/admin/portal-accounts", "admin", """
            {"applicantId":"%s","login":"%s","password":"%s","role":"APPLICANT"}
            """.formatted(id, portalLogin, STAFF_PASSWORD), 201);
        request("GET", path, portalLogin, STAFF_PASSWORD, null, 200);
        request("GET", "/applicant/" + APPLICANT_ID + "/profile", portalLogin, STAFF_PASSWORD, null, 403);
    }


    @Test
    void multipleRolesKeepIndependentPermissionsAndCannotBeCleared() throws Exception {
        String login = "multi." + UUID.randomUUID();
        String id = demo("POST", "/admin/employees", "admin", """
            {"login":"%s","password":"%s","roles":[
              {"role":"ADMISSIONS","permission":"READ"},
              {"role":"ACCOUNTANT","permission":"READ_WRITE"}
            ]}
            """.formatted(login, STAFF_PASSWORD), 201).path("employeeId").asText();
        String employeePath = "/admin/employees/" + id;
        assertThat(demo("GET", employeePath, "admin", null, 200).path("roles").size()).isEqualTo(2);
        request("GET", "/applicant/" + APPLICANT_ID + "/profile", login, STAFF_PASSWORD, null, 200);
        request("GET", "/accountant/report/allStudentsBySpeciality", login, STAFF_PASSWORD, null, 200);
        request("PATCH", "/applicant/documents/edit/" + APPLICANT_ID, login, STAFF_PASSWORD,
            """
            {"placeOfBirth":"Запрещённое изменение"}
            """, 403);
        demo("PATCH", employeePath, "admin", """
            {"roles":[]}
            """, 400);
        demo("PATCH", employeePath, "admin", """
            {"roles":[{"role":"ADMISSIONS"},{"role":"ADMISSIONS"}]}
            """, 400);
        assertThat(demo("GET", employeePath, "admin", null, 200).path("roles").size()).isEqualTo(2);
        demo("PATCH", employeePath, "admin", """
            {"roles":[{"role":"ACCOUNTANT","permission":"READ"}]}
            """, 200);
        request("GET", "/applicant/" + APPLICANT_ID + "/profile", login, STAFF_PASSWORD, null, 403);
        request("GET", "/accountant/report/allStudentsBySpeciality", login, STAFF_PASSWORD, null, 200);
    }

    @Test
    void studentAccountCannotBeDuplicatedOrCreatedWithoutEnrollment() throws Exception {
        String prefix = "student." + UUID.randomUUID();
        demo("POST", "/admin/portal-accounts", "admin", """
            {"applicantId":"%s","login":"%s","password":"%s","role":"STUDENT"}
            """.formatted(APPLICANT_ID, prefix, STAFF_PASSWORD), 409);
        demo("POST", "/admin/portal-accounts", "admin", """
            {"applicantId":"%s","login":"%s","password":"%s","role":"STUDENT"}
            """.formatted("0b83536a-8737-5b9a-9539-8f8c9b1175c8", prefix, STAFF_PASSWORD), 404);
    }

    private JsonNode demo(String method, String path, String role, String body, int expected) throws Exception {
        return request(method, path, "demo." + role, DEMO_PASSWORD, body, expected);
    }

    private JsonNode request(String method, String path, String login, String password, String body, int expected)
            throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
            .timeout(Duration.ofSeconds(5));
        if (login != null) {
            String basic = Base64.getEncoder().encodeToString((login + ":" + password).getBytes(StandardCharsets.UTF_8));
            request.header("Authorization", "Basic " + basic);
        }
        if (body != null) {
            request.header("Content-Type", "application/json");
        }
        request.method(method, body == null ? HttpRequest.BodyPublishers.noBody()
            : HttpRequest.BodyPublishers.ofString(body));
        HttpResponse<String> response = client.send(request.build(), HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).as("%s %s: %s", method, path, response.body()).isEqualTo(expected);
        return response.body().isEmpty() ? null : json.readTree(response.body());
    }
}
