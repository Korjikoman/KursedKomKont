package com.example.kursed.admissions.repository;

import com.example.kursed.admissions.dto.AdmissionPriority;
import com.example.kursed.admissions.dto.AdmissionProgram;
import com.example.kursed.admissions.dto.ApplicantSearch;
import com.example.kursed.admissions.dto.ApplicantSearchRow;
import com.example.kursed.admissions.dto.EnrolledStudent;
import com.example.kursed.admissions.dto.EnrollmentGroup;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AdmissionRepository {
    /** Загружает каталог направлений для заявления. */
    List<AdmissionProgram> findPrograms();

    /** Читает действующих студентов и их учебные сведения. */
    List<EnrolledStudent> findStudents();

    /** Считает разные направления среди переданных UUID программ. */
    int countDirections(List<UUID> programIds);

    /** Находит открытое заявление абитуриента. */
    Optional<UUID> findOpenApplication(UUID applicantId);

    /** Создаёт заявление в текущей или последней доступной кампании. */
    Optional<UUID> createApplication(UUID applicantId);

    /** Записывает выбор направлений с приоритетами по порядку списка. */
    void replacePriorities(UUID applicationId, List<UUID> programIds);

    /** Читает приоритеты последнего заявления, которое не отменено. */
    List<AdmissionPriority> findPriorities(UUID applicantId);

    /** Проверяет, что программа есть в выбранном заявлении. */
    boolean hasPriority(UUID applicationId, UUID programId);

    /** Находит группы для программ открытого заявления и года его кампании. */
    List<EnrollmentGroup> findEnrollmentGroups(UUID applicationId);

    /** Проверяет выбранную группу и блокирует её до сохранения зачисления. */
    Optional<EnrollmentGroup> lockEnrollmentGroup(UUID applicationId, UUID programId, UUID groupId);

    /** Находит анкеты по полям имени и документам. */
    List<ApplicantSearchRow> search(ApplicantSearch filter, int limit);
}
