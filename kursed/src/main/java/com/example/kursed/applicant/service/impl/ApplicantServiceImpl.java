package com.example.kursed.applicant.service.impl;

import com.example.kursed.applicant.dto.ApplicantProfileInfoDto;
import com.example.kursed.applicant.dto.ApplicantRatingDto;
import com.example.kursed.applicant.repository.ApplicantRepository;
import com.example.kursed.applicant.service.ApplicantService;
import com.example.kursed.common.Input;
import com.example.kursed.security.Access;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ApplicantServiceImpl implements ApplicantService {
    private static final int MAX_DIRECTION_CODE_LENGTH = 50;
    private static final String RATING_FILTER_LABEL = "professionCode или specialtyId";
    private static final String SPECIALTY_NOT_FOUND = "Специальность не найдена";
    private static final String APPLICANT_NOT_FOUND = "Абитуриент не найден";

    private final ApplicantRepository applicants;

    @Override
    public ApplicantRatingDto getApplicantsRating(String requestedCode) {
        String code = Input.required(requestedCode, MAX_DIRECTION_CODE_LENGTH, RATING_FILTER_LABEL);
        UUID specialtyId = Input.uuidOrNull(code);
        if (specialtyId != null) {
            code = applicants.findSpecialtyCode(specialtyId)
                .orElseThrow(() -> Input.missing(SPECIALTY_NOT_FOUND));
        }
        return new ApplicantRatingDto(HttpStatus.OK.value(), applicants.getRatingByProfessionCode(code), false, null);
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ApplicantProfileInfoDto getProfile() {
        UUID applicantId = Access.currentAccount().applicantId();
        if (applicantId == null) {
            throw Input.missing(APPLICANT_NOT_FOUND);
        }
        ApplicantProfileInfoDto profile = applicants.findProfile(applicantId)
            .orElseThrow(() -> Input.missing(APPLICANT_NOT_FOUND));
        return profile.withFiles(applicants.findFiles(applicantId));
    }
}
