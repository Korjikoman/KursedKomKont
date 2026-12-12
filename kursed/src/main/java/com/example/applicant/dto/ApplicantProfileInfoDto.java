package com.example.kursed.applicant.dto;

import com.example.kursed.utils.dto.FileResponseDto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@AllArgsConstructor
@Builder
public class ApplicantProfileInfoDto{
    private Integer passportSeries;
    private Integer passportNumber;
    private String kemVidan;
    private LocalDate dataVidachi;
    private String codePodrazdelenia;
    String name;
    String surname;
    String patronymic;
    String gender;
    String placeOfBirth;
    String snils;
    String attestatNumber;
    Double rating;
    FileResponseDto passportFile;
    FileResponseDto snilsFile;
    FileResponseDto attestatFile;

}
