package com.example.kursed.applicant.repository;

import com.example.kursed.applicant.dto.ApplicantProfileInfoDto;
import com.example.kursed.applicant.dto.ApplicantsRatingFromRepoDto;
import com.example.kursed.applicant.dto.DocumentType;
import com.example.kursed.utils.dto.FileResponseDto;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface ApplicantRepository {
    /** Читает конкурсный список по коду направления с приоритетами и суммами баллов. */
    List<ApplicantsRatingFromRepoDto> getRatingByProfessionCode(String professionCode);

    /** Находит код специальности по UUID для поиска рейтинга. */
    Optional<String> findSpecialtyCode(UUID specialtyId);

    /** Читает сведения анкеты и средний балл абитуриента. */
    Optional<ApplicantProfileInfoDto> findProfile(UUID applicantId);

    /** Загружает прикреплённые файлы абитуриента по типам документов. */
    Map<DocumentType, FileResponseDto> findFiles(UUID applicantId);
}
