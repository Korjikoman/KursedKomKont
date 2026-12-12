package com.example.kursed.applicant.controller;

import com.example.kursed.applicant.dto.ApplicantProfileInfoDto;
import com.example.kursed.applicant.dto.ApplicantRatingDto;
import com.example.kursed.applicant.dto.ProfessionCodeDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.UUID;

@RequestMapping("/applicant")
public interface ApplicantController {

    @Operation(
        summary = "посмотреть общий  рейтинг абитуриентов"
    )
    @ApiResponses({
        @ApiResponse(
            responseCode = "200",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = ApplicantRatingDto.class)
            )
        ),
        @ApiResponse(
            responseCode = "404",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = ApplicantRatingDto.class)
            )
        ),
        @ApiResponse(
            responseCode = "403",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = ApplicantRatingDto.class)
            )
        ),
        @ApiResponse(
            responseCode = "500",
            description = "Internal Server Error",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = ApplicantRatingDto.class)
            )
        ),
    })
    @GetMapping("/applicants/rating")
    ApplicantRatingDto getRatingOfApplicants(@RequestBody ProfessionCodeDto professionCode);


    @Operation(
        summary = "посмотреть профиль абитуриента"
    )
    @ApiResponses({
        @ApiResponse(
            responseCode = "200",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = ApplicantProfileInfoDto.class)
            )
        ),
        @ApiResponse(
            responseCode = "404",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "403",
            content = @Content
        ),
        @ApiResponse(
            responseCode = "500",
            description = "Internal Server Error",
            content = @Content
        ),
    })
    @GetMapping("/{applicantId}/profile")
    ApplicantProfileInfoDto getProfile(@PathVariable("applicantId") UUID applicantId);

}
