package com.example.kursed.admissions.service;

import com.example.kursed.admissions.dto.Certificate;
import com.example.kursed.admissions.dto.Profile;
import com.example.kursed.common.MessageResponse;

import java.util.UUID;

public interface DocumentService {
    /** Создаёт анкету и сохраняет документы абитуриента в одной транзакции. */
    MessageResponse register(Profile request);

    /** Проверяет право на запись и сохраняет основные документы существующего абитуриента. */
    MessageResponse addBase(UUID applicantId, Profile request);

    /** Сохраняет аттестат и приложенный файл, проверяя, есть ли аттестат с другим номером. */
    MessageResponse addCertificate(UUID applicantId, Certificate request);

    /** Сохраняет изменения анкеты и файлов в режиме полного или частичного обновления. */
    MessageResponse replace(UUID applicantId, Profile request, boolean partial);
}
