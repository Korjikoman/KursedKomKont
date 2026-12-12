package com.example.kursed.applicant.service;

import com.example.kursed.applicant.dto.ApplicantRatingDto;


public interface ApplicantService {
    ApplicantRatingDto getApplicantsRating(String professionCode);

    //ApplicantProfileInfoDto getApplicantInfo(UUID applicantId);
}
