package com.example.kursed.admissions.service.impl;

import com.example.kursed.admissions.dto.AdmissionPriority;
import com.example.kursed.admissions.dto.AdmissionProgram;
import com.example.kursed.admissions.dto.ApplicantSearch;
import com.example.kursed.admissions.dto.ApplicantSearchResult;
import com.example.kursed.admissions.dto.EnrolledStudent;
import com.example.kursed.admissions.dto.EnrollmentGroup;
import com.example.kursed.admissions.repository.AdmissionRepository;
import com.example.kursed.admissions.repository.EnrollmentRepository;
import com.example.kursed.admissions.service.AdmissionService;
import com.example.kursed.common.Input;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AdmissionServiceImpl implements AdmissionService {
    private static final int PRIORITY_COUNT = 3;
    private static final int SEARCH_LIMIT = 50;
    private static final int NAME_LENGTH = 100;
    private static final int DIRECTION_CODE_LENGTH = 50;
    private static final int MAX_DOCUMENT_LENGTH = 20;
    private static final int PASSPORT_SERIES_LENGTH = 4;
    private static final int PASSPORT_NUMBER_LENGTH = 6;
    private static final int SNILS_LENGTH = 11;
    private static final String THREE_DIRECTIONS = "Укажите три разных направления в порядке приоритета";
    private static final String NO_CAMPAIGN = "Приёмная кампания не найдена";
    private static final String ALREADY_ENROLLED = "Приоритеты зачисленного студента нельзя изменить";
    private static final String SEARCH_REQUIRED = "Укажите ФИО, данные паспорта, СНИЛС или код направления";
    private static final String SEPARATORS = "[\\s-]+";
    private static final String DIGIT_COUNT = "[0-9]{%d}";
    private static final String INVALID_DOCUMENT = "Проверьте значение %s";
    private static final List<String> EXAM_SUBJECTS = List.of(
        "Русский язык", "Математика", "Информатика", "Физика", "Химия", "Биология",
        "История", "Обществознание", "География", "Литература", "Иностранный язык"
    );

    private final AdmissionRepository applications;
    private final EnrollmentRepository enrollment;

    @Override
    public List<AdmissionProgram> getPrograms() {
        return applications.findPrograms();
    }

    @Override
    public List<String> getExamSubjects() {
        return EXAM_SUBJECTS;
    }

    @Override
    public List<EnrolledStudent> getStudents() {
        return applications.findStudents();
    }

    @Override
    public List<AdmissionPriority> getPriorities(UUID applicantId) {
        return applications.findPriorities(applicantId);
    }

    @Override
    public List<EnrollmentGroup> getEnrollmentGroups(UUID applicantId) {
        return applications.findOpenApplication(applicantId)
            .map(applications::findEnrollmentGroups).orElseGet(List::of);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void savePriorities(UUID applicantId, List<UUID> programIds) {
        if (programIds == null || programIds.size() != PRIORITY_COUNT || programIds.stream().anyMatch(Objects::isNull)
                || applications.countDirections(programIds) != PRIORITY_COUNT) {
            throw Input.invalid(THREE_DIRECTIONS);
        }
        if (enrollment.hasStudent(applicantId)) {
            throw Input.conflict(ALREADY_ENROLLED);
        }
        UUID applicationId = applications.findOpenApplication(applicantId)
            .or(() -> applications.createApplication(applicantId))
            .orElseThrow(() -> Input.conflict(NO_CAMPAIGN));
        applications.replacePriorities(applicationId, programIds);
    }

    @Override
    public ApplicantSearchResult search(ApplicantSearch request) {
        var filter = new ApplicantSearch(Input.text(request.name(), NAME_LENGTH, "имя"),
            Input.text(request.surname(), NAME_LENGTH, "фамилия"),
            Input.text(request.patronymic(), NAME_LENGTH, "отчество"),
            document(request.passportSeries(), PASSPORT_SERIES_LENGTH, "серии паспорта"),
            document(request.passportNumber(), PASSPORT_NUMBER_LENGTH, "номера паспорта"),
            document(request.snilsNumber(), SNILS_LENGTH, "СНИЛС"),
            Input.text(request.directionCode(), DIRECTION_CODE_LENGTH, "код направления"));
        if (filter.name() == null && filter.surname() == null && filter.patronymic() == null
                && filter.passportSeries() == null && filter.passportNumber() == null && filter.snilsNumber() == null
                && filter.directionCode() == null) {
            throw Input.invalid(SEARCH_REQUIRED);
        }
        var found = applications.search(filter, SEARCH_LIMIT + 1);
        return new ApplicantSearchResult(found.stream().limit(SEARCH_LIMIT).toList(), found.size() > SEARCH_LIMIT);
    }

    private String document(String value, int width, String field) {
        String text = Input.text(value, MAX_DOCUMENT_LENGTH, field);
        if (text == null) {
            return null;
        }
        String digits = text.replaceAll(SEPARATORS, "");
        if (!digits.matches(DIGIT_COUNT.formatted(width))) {
            throw Input.invalid(INVALID_DOCUMENT.formatted(field));
        }
        return digits;
    }
}
