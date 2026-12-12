package com.example.kursed.student.repository;

import java.util.Optional;
import java.util.UUID;

public interface CurrentStudentRepository {
    /** Ищет UUID студента по UUID авторизованной учётной записи. */
    Optional<UUID> findStudentIdByAccountId(UUID accountId);
}
