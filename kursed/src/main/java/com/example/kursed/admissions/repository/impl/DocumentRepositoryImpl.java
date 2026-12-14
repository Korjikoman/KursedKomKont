package com.example.kursed.admissions.repository.impl;

import com.example.kursed.admissions.dto.ExamResult;
import com.example.kursed.admissions.dto.Identity;
import com.example.kursed.admissions.repository.DocumentRepository;
import com.example.kursed.applicant.dto.DocumentType;
import com.example.kursed.utils.dto.FileResponseDto;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class DocumentRepositoryImpl implements DocumentRepository {
    private final JdbcTemplate jdbc;

    private static final String INSERT_APPLICANT = """
        INSERT INTO public.applicant DEFAULT VALUES RETURNING applicant_id
        """;

    private static final String SELECT_APPLICANT_FOR_UPDATE = """
        SELECT applicant_id FROM public.applicant WHERE applicant_id = ? FOR UPDATE
        """;

    private static final String SELECT_CERTIFICATE_EXISTS = """
        SELECT EXISTS (SELECT 1 FROM public.certificate WHERE applicant_id = ?)
        """;

    private static final String SELECT_CERTIFICATE_UPLOAD_DATE = """
        SELECT upload_date FROM public.certificate WHERE applicant_id = ?
        """;

    private static final String SELECT_FILE_NAMES = """
        SELECT document_type, filename FROM public.applicant_document WHERE applicant_id = ?
        """;
    private static final String SELECT_EXAM_RESULTS = """
        SELECT exam_type, score, exam_year FROM public.exam_result WHERE applicant_id = ?
        ORDER BY exam_year DESC, exam_type, score DESC, exam_result_id
        """;
    private static final String DELETE_EXAM_RESULTS = """
        DELETE FROM public.exam_result WHERE applicant_id = ?
        """;
    private static final String INSERT_EXAM_RESULT = """
        INSERT INTO public.exam_result (applicant_id, exam_type, score, exam_year) VALUES (?, ?, ?, ?)
        """;

    private static final String COLUMN_DOCUMENT_TYPE = "document_type";
    private static final String COLUMN_FILENAME = "filename";
    private static final String COLUMN_EXAM_TYPE = "exam_type";
    private static final String COLUMN_SCORE = "score";
    private static final String COLUMN_EXAM_YEAR = "exam_year";

    private static final String SAVE_APPLICANT_IDENTITY = """
        SELECT public.kk_save_applicant_identity(
            p_applicant_id => ?, p_series => ?, p_number => ?, p_issued_by => ?,
            p_issue_date => ?, p_subdivision_code => ?, p_name => ?, p_surname => ?,
            p_patronymic => ?, p_birth_date => ?, p_address => ?, p_gender => ?::smallint,
            p_place_of_birth => ?, p_snils => ?
        )
        """;

    private static final String SAVE_APPLICANT_CERTIFICATE = """
        SELECT public.kk_add_applicant_certificate(?, ?, ?, ?)
        """;

    private static final String UPSERT_APPLICANT_DOCUMENT = """
        INSERT INTO public.applicant_document (applicant_id, document_type, filename, content_type, content)
        VALUES (?, ?, ?, ?, ?)
        ON CONFLICT (applicant_id, document_type) DO UPDATE
            SET filename = excluded.filename, content_type = excluded.content_type, content = excluded.content
        """;

    @Override
    public UUID createApplicant() {
        return jdbc.queryForObject(INSERT_APPLICANT, UUID.class);
    }

    @Override
    public boolean lockApplicant(UUID applicantId) {
        return !jdbc.queryForList(SELECT_APPLICANT_FOR_UPDATE, UUID.class, applicantId).isEmpty();
    }

    @Override
    public boolean hasCertificate(UUID applicantId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(SELECT_CERTIFICATE_EXISTS, Boolean.class, applicantId));
    }

    @Override
    public Optional<LocalDate> findCertificateUploadDate(UUID applicantId) {
        return jdbc.queryForList(SELECT_CERTIFICATE_UPLOAD_DATE, LocalDate.class, applicantId).stream().findFirst();
    }

    @Override
    public Map<DocumentType, String> findFileNames(UUID applicantId) {
        return jdbc.query(SELECT_FILE_NAMES, rs -> {
            Map<DocumentType, String> names = new EnumMap<>(DocumentType.class);
            while (rs.next()) {
                names.put(DocumentType.valueOf(rs.getString(COLUMN_DOCUMENT_TYPE)), rs.getString(COLUMN_FILENAME));
            }
            return names;
        }, applicantId);
    }

    @Override
    public List<ExamResult> findExamResults(UUID applicantId) {
        return jdbc.query(SELECT_EXAM_RESULTS, (rs, row) -> new ExamResult(
            rs.getString(COLUMN_EXAM_TYPE), rs.getInt(COLUMN_SCORE), rs.getInt(COLUMN_EXAM_YEAR)), applicantId);
    }

    @Override
    public void replaceExamResults(UUID applicantId, List<ExamResult> results) {
        jdbc.update(DELETE_EXAM_RESULTS, applicantId);
        if (!results.isEmpty()) {
            jdbc.batchUpdate(INSERT_EXAM_RESULT, results, results.size(), (statement, result) -> {
                statement.setObject(1, applicantId);
                statement.setString(2, result.examType());
                statement.setInt(3, result.score());
                statement.setInt(4, result.examYear());
            });
        }
    }

    @Override
    public void saveIdentity(UUID applicantId, Identity identity) {
        jdbc.queryForList(SAVE_APPLICANT_IDENTITY,
            applicantId, identity.series(), identity.number(), identity.issuedBy(), identity.issueDate(),
            identity.subdivisionCode(), identity.name(), identity.surname(), identity.patronymic(), identity.birthDate(),
            identity.address(), identity.gender(), identity.placeOfBirth(), identity.snils());
    }

    @Override
    public void saveCertificate(UUID applicantId, String number, LocalDate uploadDate, boolean replace) {
        jdbc.queryForList(SAVE_APPLICANT_CERTIFICATE, applicantId, number, uploadDate, replace);
    }

    @Override
    public void saveFile(UUID applicantId, DocumentType type, FileResponseDto file) {
        jdbc.update(UPSERT_APPLICANT_DOCUMENT, applicantId, type.name(), file.filename(), file.contentType(), file.content());
    }
}
