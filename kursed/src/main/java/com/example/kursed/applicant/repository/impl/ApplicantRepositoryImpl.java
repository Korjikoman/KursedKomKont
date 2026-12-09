package com.example.kursed.applicant.repository.impl;

import com.example.kursed.applicant.dto.ApplicantProfileInfoDto;
import com.example.kursed.applicant.dto.ApplicantsRatingFromRepoDto;
import com.example.kursed.applicant.dto.DocumentType;
import com.example.kursed.applicant.dto.PassportDto;
import com.example.kursed.applicant.repository.ApplicantRepository;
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
public class ApplicantRepositoryImpl implements ApplicantRepository {
    private final JdbcTemplate jdbc;

    private static final String SELECT_STUDENT_RATING_BY_PROFESSION = """
        SELECT * FROM public.student_rating_by_direction(?)
        """;

    private static final String SELECT_SPECIALITY_CODE_BY_SPECIALITY_ID = """
        SELECT specialty_code FROM public.specialty WHERE specialty_id = ?
        """;

    private static final String SELECT_PROFILE_BY_APPLICANT_ID = """
        SELECT * FROM public.kk_applicant_profile(?)
        """;

    private static final String SELECT_FILES_BY_APPLICANT_ID = """
        SELECT document_type, filename, content_type, content
            FROM public.applicant_document WHERE applicant_id = ?
        """;

    private static final String COLUMN_FULL_NAME = "full_name";
    private static final String COLUMN_SNILS = "snils";
    private static final String COLUMN_PRIORITY = "priority";
    private static final String COLUMN_TOTAL_SCORE = "total_score";
    private static final String COLUMN_SPECIALTY_CODE = "specialty_code";
    private static final String COLUMN_SERIES = "series";
    private static final String COLUMN_PASSPORT_NUMBER = "passport_number";
    private static final String COLUMN_ISSUED_BY = "issued_by";
    private static final String COLUMN_ISSUE_DATE = "issue_date";
    private static final String COLUMN_SUBDIVISION_CODE = "subdivision_code";
    private static final String COLUMN_BIRTH_DATE = "birth_date";
    private static final String COLUMN_ADDRESS = "address";
    private static final String COLUMN_GIVEN_NAME = "given_name";
    private static final String COLUMN_SURNAME = "surname";
    private static final String COLUMN_PATRONYMIC = "patronymic";
    private static final String COLUMN_GENDER = "gender";
    private static final String COLUMN_PLACE_OF_BIRTH = "place_of_birth";
    private static final String COLUMN_CERTIFICATE_NUMBER = "certificate_number";
    private static final String COLUMN_RATING = "rating";
    private static final String COLUMN_CONTENT = "content";
    private static final String COLUMN_DOCUMENT_TYPE = "document_type";
    private static final String COLUMN_FILENAME = "filename";
    private static final String COLUMN_CONTENT_TYPE = "content_type";

    @Override
    public List<ApplicantsRatingFromRepoDto> getRatingByProfessionCode(String professionCode) {
        return jdbc.query(SELECT_STUDENT_RATING_BY_PROFESSION,
            (rs, row) -> new ApplicantsRatingFromRepoDto(rs.getString(COLUMN_FULL_NAME), rs.getString(COLUMN_SNILS),
                rs.getObject(COLUMN_PRIORITY, Integer.class), rs.getDouble(COLUMN_TOTAL_SCORE)), professionCode);
    }

    @Override
    public Optional<String> findSpecialtyCode(UUID specialtyId) {
        return jdbc.query(SELECT_SPECIALITY_CODE_BY_SPECIALITY_ID,
            (rs, row) -> rs.getString(COLUMN_SPECIALTY_CODE), specialtyId).stream().findFirst();
    }

    @Override
    public Optional<ApplicantProfileInfoDto> findProfile(UUID applicantId) {
        return jdbc.query(SELECT_PROFILE_BY_APPLICANT_ID, (rs, row) -> {
            PassportDto passport = new PassportDto(rs.getString(COLUMN_SERIES), rs.getString(COLUMN_PASSPORT_NUMBER),
                rs.getString(COLUMN_ISSUED_BY), rs.getObject(COLUMN_ISSUE_DATE, LocalDate.class),
                rs.getString(COLUMN_SUBDIVISION_CODE), rs.getObject(COLUMN_BIRTH_DATE, LocalDate.class), rs.getString(COLUMN_ADDRESS));
            return new ApplicantProfileInfoDto(passport, rs.getString(COLUMN_GIVEN_NAME), rs.getString(COLUMN_SURNAME),
                rs.getString(COLUMN_PATRONYMIC), rs.getObject(COLUMN_GENDER, Integer.class), rs.getString(COLUMN_PLACE_OF_BIRTH),
                rs.getString(COLUMN_SNILS), rs.getString(COLUMN_CERTIFICATE_NUMBER), rs.getBigDecimal(COLUMN_RATING), null, null, null);
        }, applicantId).stream().findFirst();
    }

    @Override
    public Map<DocumentType, FileResponseDto> findFiles(UUID applicantId) {
        return jdbc.query(SELECT_FILES_BY_APPLICANT_ID, rs -> {
                Map<DocumentType, FileResponseDto> files = new EnumMap<>(DocumentType.class);
                while (rs.next()) {
                    byte[] content = rs.getBytes(COLUMN_CONTENT);
                    files.put(DocumentType.valueOf(rs.getString(COLUMN_DOCUMENT_TYPE)),
                        new FileResponseDto(rs.getString(COLUMN_FILENAME), rs.getString(COLUMN_CONTENT_TYPE),
                            content.length, content));
                }
                return files;
            }, applicantId);
    }
}
