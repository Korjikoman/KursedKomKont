package com.example.kursed.admissions.service.impl;

import com.example.kursed.admin.dto.PortalCreate;
import com.example.kursed.admin.service.EmployeeService;
import com.example.kursed.admissions.dto.*;
import com.example.kursed.admissions.repository.DocumentRepository;
import com.example.kursed.admissions.service.DocumentService;
import com.example.kursed.admissions.service.AdmissionService;
import com.example.kursed.admissions.service.EnrollmentService;
import com.example.kursed.applicant.dto.DocumentType;
import com.example.kursed.applicant.repository.ApplicantRepository;
import com.example.kursed.common.Input;
import com.example.kursed.common.MessageResponse;
import com.example.kursed.common.SecureGenerator;
import com.example.kursed.security.Access;
import com.example.kursed.security.Role;
import com.example.kursed.utils.dto.FileResponseDto;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Year;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DocumentServiceImpl implements DocumentService {
    private static final int MAX_FILE_MEBIBYTES = 5;
    private static final int MAX_FILE_BYTES = MAX_FILE_MEBIBYTES * 1024 * 1024;
    private static final int MAX_FILENAME_LENGTH = 255;
    private static final int MAX_CONTENT_TYPE_LENGTH = 150;
    private static final int MAX_CERTIFICATE_NUMBER_LENGTH = 100;
    private static final int PASSPORT_SERIES_WIDTH = 4;
    private static final int PASSPORT_NUMBER_WIDTH = 6;
    private static final int MAX_PASSPORT_DIGITS_INPUT_LENGTH = 20;
    private static final int MAX_ISSUED_BY_LENGTH = 255;
    private static final int MAX_SUBDIVISION_CODE_LENGTH = 20;
    private static final int MAX_NAME_PART_LENGTH = 100;
    private static final int MAX_ADDRESS_LENGTH = 500;
    private static final int MAX_PLACE_OF_BIRTH_LENGTH = 255;
    private static final int GENDER_MALE = 1;
    private static final int GENDER_FEMALE = 2;
    private static final int MAX_SNILS_INPUT_LENGTH = 20;
    private static final int SNILS_DIGIT_COUNT = 11;
    private static final int PASSWORD_LENGTH = 16;
    private static final String APPLICANT_LOGIN_PREFIX = "applicant.";

    private static final String CERTIFICATE_NUMBER_FIELD = "attestatNumber";
    private static final String PASSPORT_SERIES_FIELD = "passportSeries";
    private static final String PASSPORT_NUMBER_FIELD = "passportNumber";
    private static final String ISSUED_BY_FIELD = "kemVidan";
    private static final String SUBDIVISION_CODE_FIELD = "codePodrazdelenia";
    private static final String NAME_FIELD = "name";
    private static final String SURNAME_FIELD = "surname";
    private static final String PATRONYMIC_FIELD = "patronymic";
    private static final String ADDRESS_FIELD = "address";
    private static final String PLACE_OF_BIRTH_FIELD = "placeOfBirth";
    private static final String SNILS_FIELD = "snilsNumber";
    private static final String FILENAME_FIELD = "filename";
    private static final String CONTENT_TYPE_FIELD = "contentType";

    private static final String WHITESPACE_PATTERN = "\\s+";
    private static final String PASSPORT_DIGITS_PATTERN_FORMAT = "[0-9]{1,%d}";
    private static final String SNILS_SEPARATORS_PATTERN = "[\\s-]+";
    private static final String SNILS_DIGITS_PATTERN = "[0-9]{" + SNILS_DIGIT_COUNT + "}";
    private static final String SNILS_GROUPS_PATTERN = "^(...)(...)(...)(..)$";
    private static final String SNILS_GROUP_REPLACEMENT = "$1-$2-$3 $4";
    private static final String EMPTY_TEXT = "";
    private static final String PASSPORT_PADDING = "0";
    private static final String UNIX_PATH_SEPARATOR = "/";
    private static final String WINDOWS_PATH_SEPARATOR = "\\";

    private static final String PROFILE_CREATED = "Профиль абитуриента создан";
    private static final String BASE_DOCUMENTS_SAVED = "Основные документы сохранены";
    private static final String CERTIFICATE_SAVED = "Аттестат сохранён";
    private static final String DOCUMENTS_UPDATED = "Документы обновлены";
    private static final String DOCUMENT_CHANGES_REQUIRED = "Укажите хотя бы одно изменяемое поле или файл";
    private static final String CERTIFICATE_NUMBER_REQUIRED_FOR_DATE = "Для даты загрузки укажите attestatNumber";
    private static final String CERTIFICATE_NUMBER_REQUIRED_FOR_FILE = "Для нового аттестата укажите attestatNumber";
    private static final String ISSUE_DATE_REQUIRED = "Укажите dataVidachi";
    private static final String INVALID_GENDER = "Gender должен быть " + GENDER_MALE + " или " + GENDER_FEMALE;
    private static final String ISSUE_BEFORE_BIRTH = "Дата выдачи паспорта предшествует дате рождения";
    private static final String INVALID_FIELD_FORMAT = "Недопустимое значение %s";
    private static final String INVALID_SNILS_LENGTH = "СНИЛС должен содержать " + SNILS_DIGIT_COUNT + " цифр";
    private static final String INVALID_FILENAME = "Укажите имя файла без пути и управляющих символов";
    private static final String CONCRETE_CONTENT_TYPE_REQUIRED = "Укажите конкретный MIME-тип файла";
    private static final String INVALID_CONTENT_TYPE = "Некорректный MIME-тип файла";
    private static final String INVALID_FILE_SIZE =
        "Размер файла должен совпадать с content и составлять от 1 байта до " + MAX_FILE_MEBIBYTES + " МБ";
    private static final String APPLICANT_NOT_FOUND = "Абитуриент не найден";
    private static final int MAX_EXAM_RESULTS = 100;
    private static final int EXAM_NAME_LENGTH = 100;
    private static final int MIN_EXAM_SCORE = 0;
    private static final int MAX_EXAM_SCORE = 100;
    private static final int MIN_EXAM_YEAR = 1900;
    private static final String EXAM_TYPE_FIELD = "название экзамена";
    private static final String EXAM_RESULT_REQUIRED = "Укажите предмет, балл и год экзамена";
    private static final String EXAM_SCORE_RANGE = "Балл экзамена должен быть от 0 до 100";
    private static final String EXAM_YEAR_RANGE = "Год экзамена должен быть от 1900 до текущего года";
    private static final String TOO_MANY_EXAM_RESULTS = "Можно указать не больше 100 результатов экзаменов";

    private final DocumentRepository documents;
    private final ApplicantRepository applicants;
    private final EmployeeService employeeService;
    private final EnrollmentService enrollment;
    private final AdmissionService admissions;

    @Override
    @Transactional
    public RegisterResponseDto register(Profile request) {
        UUID id = documents.createApplicant();
        saveProfile(id, request, false, false);
        admissions.savePriorities(id, request.programPriorities());
        saveExamResults(id, request.examResults());
        PortalCreate createRequest = createApplicantAccount(id);
        var account = employeeService.createPortalAccount(createRequest);
        var credentials = new RegisteredApplicantAccount(id, account.login(), createRequest.password(), account.role());
        return new RegisterResponseDto(HttpStatus.CREATED.value(), PROFILE_CREATED, credentials);
    }

    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ApplicantEditProfile getEditProfile(UUID applicantId) {
        var profile = applicants.findProfile(applicantId).orElseThrow(() -> Input.missing(APPLICANT_NOT_FOUND));
        return new ApplicantEditProfile(profile, documents.findCertificateUploadDate(applicantId).orElse(null),
            documents.findFileNames(applicantId), admissions.getPriorities(applicantId), documents.findExamResults(applicantId));
    }

    private PortalCreate createApplicantAccount(UUID id) {
        String login = APPLICANT_LOGIN_PREFIX + id;
        String password = SecureGenerator.generatePassword(PASSWORD_LENGTH);
        return new PortalCreate(id, login, password, Role.APPLICANT);
    }

    @Override
    @Transactional
    public MessageResponse addBase(UUID applicantId, Profile request) {
        authorizeAndLock(applicantId);
        saveProfile(applicantId, request, false, false);
        return new MessageResponse(HttpStatus.OK.value(), BASE_DOCUMENTS_SAVED, applicantId);
    }

    @Override
    @Transactional
    public MessageResponse addCertificate(UUID applicantId, Certificate request) {
        authorizeAndLock(applicantId);
        String number = Input.required(request.attestatNumber(), MAX_CERTIFICATE_NUMBER_LENGTH, CERTIFICATE_NUMBER_FIELD);
        documents.saveCertificate(applicantId, number, request.attestatUploadDate(), false);
        storeFile(applicantId, DocumentType.CERTIFICATE, request.attestatFile());
        return new MessageResponse(HttpStatus.OK.value(), CERTIFICATE_SAVED, applicantId);
    }

    @Override
    @Transactional
    public MessageResponse replace(UUID applicantId, Profile request, boolean partial) {
        authorizeAndLock(applicantId);
        if (!partial || request.hasDocumentChanges()) {
            saveProfile(applicantId, request, partial, true);
        } else if (request.programPriorities() == null && request.examResults() == null) {
            throw Input.invalid(DOCUMENT_CHANGES_REQUIRED);
        }
        if (request.programPriorities() != null) {
            admissions.savePriorities(applicantId, request.programPriorities());
        }
        saveExamResults(applicantId, request.examResults());
        return new MessageResponse(HttpStatus.OK.value(), DOCUMENTS_UPDATED, applicantId);
    }

    @Override
    @Transactional
    public EnrollmentResult move(UUID applicantId, UUID programId, UUID groupId) {
        return enrollment.enroll(applicantId, programId, groupId);
    }

    private void saveProfile(UUID id, Profile request, boolean partial, boolean replaceCertificate) {
        if (request.hasIdentityFields() || !partial) {
            documents.saveIdentity(id, validatedIdentity(request, partial));
        }
        if (request.attestatNumber() != null) {
            String number = Input.required(request.attestatNumber(), MAX_CERTIFICATE_NUMBER_LENGTH, CERTIFICATE_NUMBER_FIELD);
            documents.saveCertificate(id, number, request.attestatUploadDate(), replaceCertificate);
        } else if (request.attestatUploadDate() != null) {
            throw Input.invalid(CERTIFICATE_NUMBER_REQUIRED_FOR_DATE);
        } else if (request.attestatFile() != null && !documents.hasCertificate(id)) {
            throw Input.invalid(CERTIFICATE_NUMBER_REQUIRED_FOR_FILE);
        }
        storeFile(id, DocumentType.PASSPORT, request.passportFile());
        storeFile(id, DocumentType.SNILS, request.snilsFile());
        storeFile(id, DocumentType.CERTIFICATE, request.attestatFile());
    }

    private void saveExamResults(UUID applicantId, List<ExamResult> results) {
        if (results == null) {
            return;
        }
        if (results.size() > MAX_EXAM_RESULTS) {
            throw Input.invalid(TOO_MANY_EXAM_RESULTS);
        }
        int currentYear = Year.now().getValue();
        List<ExamResult> valid = results.stream().map(result -> {
            if (result == null || result.score() == null || result.examYear() == null) {
                throw Input.invalid(EXAM_RESULT_REQUIRED);
            }
            if (result.score() < MIN_EXAM_SCORE || result.score() > MAX_EXAM_SCORE) {
                throw Input.invalid(EXAM_SCORE_RANGE);
            }
            if (result.examYear() < MIN_EXAM_YEAR || result.examYear() > currentYear) {
                throw Input.invalid(EXAM_YEAR_RANGE);
            }
            return new ExamResult(Input.required(result.examType(), EXAM_NAME_LENGTH, EXAM_TYPE_FIELD),
                result.score(), result.examYear());
        }).toList();
        documents.replaceExamResults(applicantId, valid);
    }

    private Identity validatedIdentity(Profile request, boolean partial) {
        if (!partial && request.dataVidachi() == null) {
            throw Input.invalid(ISSUE_DATE_REQUIRED);
        }
        Integer gender = request.gender();
        if (gender != null && gender != GENDER_MALE && gender != GENDER_FEMALE) {
            throw Input.invalid(INVALID_GENDER);
        }
        if (request.birthDate() != null && request.dataVidachi() != null
                && request.dataVidachi().isBefore(request.birthDate())) {
            throw Input.invalid(ISSUE_BEFORE_BIRTH);
        }
        return new Identity(
            digits(request.passportSeries(), PASSPORT_SERIES_WIDTH, PASSPORT_SERIES_FIELD, partial),
            digits(request.passportNumber(), PASSPORT_NUMBER_WIDTH, PASSPORT_NUMBER_FIELD, partial),
            field(request.kemVidan(), MAX_ISSUED_BY_LENGTH, ISSUED_BY_FIELD, partial), request.dataVidachi(),
            field(request.codePodrazdelenia(), MAX_SUBDIVISION_CODE_LENGTH, SUBDIVISION_CODE_FIELD, partial),
            field(request.name(), MAX_NAME_PART_LENGTH, NAME_FIELD, partial),
            field(request.surname(), MAX_NAME_PART_LENGTH, SURNAME_FIELD, partial),
            Input.text(request.patronymic(), MAX_NAME_PART_LENGTH, PATRONYMIC_FIELD), request.birthDate(),
            Input.text(request.address(), MAX_ADDRESS_LENGTH, ADDRESS_FIELD), gender == null ? null : gender.shortValue(),
            Input.text(request.placeOfBirth(), MAX_PLACE_OF_BIRTH_LENGTH, PLACE_OF_BIRTH_FIELD),
            snils(request.snilsNumber(), partial));
    }

    private String digits(String value, int width, String name, boolean partial) {
        String text = field(value, MAX_PASSPORT_DIGITS_INPUT_LENGTH, name, partial);
        if (text == null) {
            return null;
        }
        String digits = text.replaceAll(WHITESPACE_PATTERN, EMPTY_TEXT);
        if (!digits.matches(String.format(Locale.ROOT, PASSPORT_DIGITS_PATTERN_FORMAT, width))) {
            throw Input.invalid(INVALID_FIELD_FORMAT.formatted(name));
        }
        return PASSPORT_PADDING.repeat(width - digits.length()) + digits;
    }

    private String snils(String value, boolean partial) {
        String text = field(value, MAX_SNILS_INPUT_LENGTH, SNILS_FIELD, partial);
        if (text == null) {
            return null;
        }
        String digits = text.replaceAll(SNILS_SEPARATORS_PATTERN, EMPTY_TEXT);
        if (!digits.matches(SNILS_DIGITS_PATTERN)) {
            throw Input.invalid(INVALID_SNILS_LENGTH);
        }
        return digits.replaceFirst(SNILS_GROUPS_PATTERN, SNILS_GROUP_REPLACEMENT);
    }

    private String field(String field, int maxLength, String name, boolean partial) {
        return partial ? Input.text(field, maxLength, name) : Input.required(field, maxLength, name);
    }

    private void storeFile(UUID applicantId, DocumentType type, Upload upload) {
        if (upload == null) {
            return;
        }
        String filename = Input.required(upload.filename(), MAX_FILENAME_LENGTH, FILENAME_FIELD);
        if (filename.contains(UNIX_PATH_SEPARATOR) || filename.contains(WINDOWS_PATH_SEPARATOR)
                || filename.chars().anyMatch(Character::isISOControl)) {
            throw Input.invalid(INVALID_FILENAME);
        }
        String contentType = Input.required(upload.contentType(), MAX_CONTENT_TYPE_LENGTH, CONTENT_TYPE_FIELD);
        try {
            MediaType parsed = MediaType.parseMediaType(contentType);
            if (!parsed.isConcrete() || contentType.chars().anyMatch(Character::isISOControl)) {
                throw Input.invalid(CONCRETE_CONTENT_TYPE_REQUIRED);
            }
        } catch (IllegalArgumentException exception) {
            throw Input.invalid(INVALID_CONTENT_TYPE);
        }
        byte[] content = upload.content();
        if (content == null || content.length == 0 || content.length > MAX_FILE_BYTES
                || (upload.size() != null && upload.size() != content.length)) {
            throw Input.invalid(INVALID_FILE_SIZE);
        }
        documents.saveFile(applicantId, type, new FileResponseDto(filename, contentType, content.length, content));
    }

    private void authorizeAndLock(UUID applicantId) {
        Access.requireOwnerOrEmployee(applicantId);
        if (!documents.lockApplicant(applicantId)) {
            throw Input.missing(APPLICANT_NOT_FOUND);
        }
    }
}
