package com.example.kursed.applicant.dto;

public record ApplicantsRatingFromRepoDto(
    String studentFullName,
    String snils,
    Integer priority,
    Double totalScore
) {}
