package com.example.kursed.admissions.repository.impl;

import com.example.kursed.admissions.dto.Identity;
import com.example.kursed.admissions.repository.DocumentRepository;
import com.example.kursed.applicant.dto.DocumentType;
import com.example.kursed.utils.dto.FileResponseDto;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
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
