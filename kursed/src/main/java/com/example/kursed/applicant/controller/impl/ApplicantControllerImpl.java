package com.example.kursed.applicant.controller.impl;

import com.example.kursed.applicant.controller.ApplicantController;
import com.example.kursed.applicant.dto.ApplicantProfileInfoDto;
import com.example.kursed.applicant.dto.ApplicantRatingDto;
import com.example.kursed.applicant.service.ApplicantService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class ApplicantControllerImpl implements ApplicantController {
    private final ApplicantService applicants;

    @Override
    public ApplicantRatingDto getRatingOfApplicants(String professionCode, UUID specialtyId) {
        String code = professionCode;
        if (code == null && specialtyId != null) {
            code = specialtyId.toString();
        }

        return applicants.getApplicantsRating(code);
    }

    @Override
    public ApplicantProfileInfoDto getProfile(UUID applicantId) {
        return applicants.getProfile(applicantId);
    }
}
