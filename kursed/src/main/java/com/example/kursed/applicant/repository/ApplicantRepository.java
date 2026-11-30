package com.example.kursed.applicant.repository;

import com.example.kursed.applicant.dto.ApplicantsRatingFromRepoDto;

import java.util.List;

public interface ApplicantRepository {
    List<ApplicantsRatingFromRepoDto> getRatingByProfessionCode(String professionCode);

}
