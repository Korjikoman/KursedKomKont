package com.example.kursed.applicant.service.impl;

import com.example.kursed.applicant.dto.ApplicantRatingDto;
import com.example.kursed.applicant.dto.ApplicantsRatingFromRepoDto;
import com.example.kursed.applicant.repository.ApplicantRepository;
import com.example.kursed.applicant.service.ApplicantService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ApplicantServiceImpl implements ApplicantService {
    private final ApplicantRepository applicantRepository;

    @Override
    public ApplicantRatingDto getApplicantsRating(String professionCode) {
        List<ApplicantsRatingFromRepoDto> result;

        // отбор по конкретному направлению
        try {
            result = applicantRepository.getRatingByProfessionCode(professionCode);

        } catch (DataAccessException e) {
            return new ApplicantRatingDto(
                List.of(),
                true,
                e.getMessage()
            );
        }
        return new ApplicantRatingDto(
            result,
            false,
            null
        );
    }

}
