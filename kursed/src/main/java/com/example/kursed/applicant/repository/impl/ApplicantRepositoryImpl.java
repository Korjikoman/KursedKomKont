package com.example.kursed.applicant.repository.impl;

import com.example.kursed.applicant.dto.ApplicantsRatingFromRepoDto;
import com.example.kursed.applicant.repository.ApplicantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class ApplicantRepositoryImpl implements ApplicantRepository {
    private final JdbcTemplate jdbcTemplate;

    private static final String GET_RATING_BY_PROFESSION_CODE = """
        SELECT * FROM public.student_rating_by_direction(?)
        """;


    @Override
    public List<ApplicantsRatingFromRepoDto> getRatingByProfessionCode(String professionCode) {
        return jdbcTemplate.query(
            GET_RATING_BY_PROFESSION_CODE,
            (rs, rowNum) -> new ApplicantsRatingFromRepoDto(
                rs.getString("full_name"),
                rs.getString("snils"),
                rs.getObject("priority", Integer.class),
                rs.getDouble("total_score")
            ),
            professionCode
        );
    }
}
