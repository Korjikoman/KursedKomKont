package com.example.kursed.applicant.controller.impl;

import com.example.kursed.applicant.controller.ApplicantController;
import com.example.kursed.applicant.dto.ApplicantProfileInfoDto;
import com.example.kursed.applicant.dto.ApplicantRatingDto;
import com.example.kursed.applicant.service.ApplicantService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class ApplicantControllerImpl implements ApplicantController {
    private final ApplicantService applicants;

    private static final Integer PROFESSION_CODE_IS_NULL_ERROR_CODE = 500;
    private static final String PROFESSION_CODE_IS_NULL_ERROR_RESPONSE = "Код специальности не может быть null";

    @Override
    public ApplicantRatingDto getRatingOfApplicants(String professionCode) {
        if (professionCode == null) {
            return new ApplicantRatingDto(PROFESSION_CODE_IS_NULL_ERROR_CODE,null,true,PROFESSION_CODE_IS_NULL_ERROR_RESPONSE);
        }

        return applicants.getApplicantsRating(professionCode);
    }

    @Override
    public ApplicantProfileInfoDto getProfile() {
        return applicants.getProfile();
    }
}
