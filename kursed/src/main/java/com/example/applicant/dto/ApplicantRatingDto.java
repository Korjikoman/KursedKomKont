package com.example.kursed.applicant.dto;

import java.util.List;

public record ApplicantRatingDto(
    List<ApplicantsRatingFromRepoDto> applicantsData,
    Boolean isError,
    String error
) {}
