package com.example.kursed.applicant.service;

import com.example.kursed.applicant.dto.ApplicantProfileInfoDto;
import com.example.kursed.applicant.dto.ApplicantRatingDto;

public interface ApplicantService {
    /** Подбирает направление по коду или UUID специальности и формирует конкурсный рейтинг. */
    ApplicantRatingDto getApplicantsRating(String professionCode);

    /** Проверяет доступ к анкете и дополняет её прикреплёнными документами. */
    ApplicantProfileInfoDto getProfile();
}
