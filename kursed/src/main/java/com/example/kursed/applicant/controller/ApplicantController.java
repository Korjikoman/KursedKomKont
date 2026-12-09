package com.example.kursed.applicant.controller;

import com.example.kursed.applicant.dto.ApplicantProfileInfoDto;
import com.example.kursed.applicant.dto.ApplicantRatingDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.UUID;

@Tag(name = "Абитуриент")
public interface ApplicantController {
    @Operation(summary = "посмотреть общий  рейтинг студентов\n",
        description = "Передайте professionCode или specialtyId.")
    @GetMapping({"/applicant/applicants/rating", "/applicants/rating"})
    ApplicantRatingDto getRatingOfApplicants(@RequestParam(required = false) String professionCode,
                                             @RequestParam(required = false) UUID specialtyId
                                             );

    @Operation(summary = "Получить профиль и прикреплённые документы абитуриента")
    @GetMapping({"/applicant/{applicantId}/profile", "/applicant/profile/{applicantId}"})
    ApplicantProfileInfoDto getProfile(@PathVariable UUID applicantId);
}
