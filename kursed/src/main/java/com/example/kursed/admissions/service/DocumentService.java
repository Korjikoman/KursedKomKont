package com.example.kursed.admissions.service;

import com.example.kursed.admissions.dto.*;
import com.example.kursed.common.MessageResponse;

import java.util.UUID;

public interface DocumentService {
    /** Создаёт анкету, документы и учётную запись абитуриента в одной транзакции. */
    RegisterResponseDto register(Profile request);

    /** Читает текущую анкету с датой аттестата и именами загруженных сканов. */
    ApplicantEditProfile getEditProfile(UUID applicantId);

    /** Проверяет право на запись и сохраняет основные документы существующего абитуриента. */
    MessageResponse addBase(UUID applicantId, Profile request);

    /** Сохраняет аттестат и приложенный файл, проверяя, есть ли аттестат с другим номером. */
    MessageResponse addCertificate(UUID applicantId, Certificate request);

    /** Сохраняет изменения анкеты и файлов в режиме полного или частичного обновления. */
    MessageResponse replace(UUID applicantId, Profile request, boolean partial);

    /** Зачисляет абитуриента и возвращает UUID студента и номер билета. */
    EnrollmentResult move(UUID applicantId, UUID programId, UUID groupId);
}
