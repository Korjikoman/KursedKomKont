package com.example.kursed.applicant.controller.impl;

import com.example.kursed.applicant.controller.ApplicantController;
import com.example.kursed.applicant.dto.ApplicantProfileInfoDto;
import com.example.kursed.applicant.dto.ApplicantRatingDto;
import com.example.kursed.applicant.dto.ProfessionCodeDto;
import com.example.kursed.applicant.service.ApplicantService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class ApplicantControllerImpl implements ApplicantController {
    private final ApplicantService applicantService;

    @Override
    public ApplicantRatingDto getRatingOfApplicants(ProfessionCodeDto professionCode) {
        return applicantService.getApplicantsRating(professionCode.professionCode());
    }

    @Override
    public ApplicantProfileInfoDto getProfile(UUID applicantId) {
        return null;
    }
}
