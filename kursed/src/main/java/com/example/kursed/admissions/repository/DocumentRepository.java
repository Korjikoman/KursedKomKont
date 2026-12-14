package com.example.kursed.admissions.repository;

import com.example.kursed.admissions.dto.ExamResult;
import com.example.kursed.admissions.dto.Identity;
import com.example.kursed.applicant.dto.DocumentType;
import com.example.kursed.utils.dto.FileResponseDto;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface DocumentRepository {
    /** Создаёт запись абитуриента и возвращает UUID для сохранения его документов. */
    UUID createApplicant();

    /** Блокирует запись абитуриента для изменения документов и сообщает, найдена ли она. */
    boolean lockApplicant(UUID applicantId);

    /** Проверяет наличие аттестата перед сохранением его файла. */
    boolean hasCertificate(UUID applicantId);

    /** Читает сохранённую дату загрузки аттестата. */
    Optional<LocalDate> findCertificateUploadDate(UUID applicantId);

    /** Читает имена сканов для формы редактирования. */
    Map<DocumentType, String> findFileNames(UUID applicantId);

    /** Читает результаты экзаменов для формы редактирования. */
    List<ExamResult> findExamResults(UUID applicantId);

    /** Заменяет результаты экзаменов абитуриента внутри транзакции анкеты. */
    void replaceExamResults(UUID applicantId, List<ExamResult> results);

    /** Сохраняет паспортные данные и СНИЛС абитуриента. */
    void saveIdentity(UUID applicantId, Identity identity);

    /** Сохраняет номер и дату загрузки аттестата с учётом разрешения на замену. */
    void saveCertificate(UUID applicantId, String number, LocalDate uploadDate, boolean replace);

    /** Добавляет или заменяет файл документа указанного типа. */
    void saveFile(UUID applicantId, DocumentType type, FileResponseDto file);
}
