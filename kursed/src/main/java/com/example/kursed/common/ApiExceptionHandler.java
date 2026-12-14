package com.example.kursed.common;

import lombok.extern.slf4j.Slf4j;
import org.postgresql.util.PSQLException;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

import java.sql.SQLException;
import java.util.Map;
import java.util.UUID;

@Slf4j
@RestControllerAdvice
public class ApiExceptionHandler {
    private static final String SQL_STATE_INVALID_IDENTITY = "P2001";
    private static final String SQL_STATE_NO_DATA_FOUND = "P0002";
    private static final Map<String, String> IDENTITY_CONFLICTS = Map.of(
        "P2002", "Этот паспорт уже указан в другой анкете. Проверьте серию и номер.",
        "P2003", "Этот СНИЛС уже указан в другой анкете. Проверьте номер.",
        "P2004", "Эти паспорт и СНИЛС уже указаны в базе. Проверьте документы."
    );
    private static final String INVALID_REQUEST = "Некорректный JSON или параметр запроса";
    private static final String ACCESS_DENIED = "Недостаточно прав для этой операции";
    private static final String DUPLICATE_ENTRY = "Запись с такими данными уже существует";
    private static final String INCOMPLETE_IDENTITY = "Заполните обязательные поля паспорта и СНИЛС";
    private static final String APPLICANT_NOT_FOUND = "Абитуриент не найден";
    private static final String DATABASE_ERROR_LOG = "Ошибка базы данных при обработке запроса ({})";
    private static final String DATABASE_ERROR = "Ошибка при обращении к базе данных";


    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<ApiError> statusError(ResponseStatusException exception) {
        return ResponseEntity.status(exception.getStatusCode())
            .body(new ApiError(exception.getStatusCode().value(), exception.getReason()));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    ResponseEntity<ApiError> invalidRequest(Exception exception) {
        return error(HttpStatus.BAD_REQUEST, INVALID_REQUEST);
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ApiError> forbidden() {
        return error(HttpStatus.FORBIDDEN, ACCESS_DENIED);
    }

    @ExceptionHandler(DataAccessException.class)
    ResponseEntity<ApiError> databaseError(DataAccessException exception) {
        if (exception instanceof DuplicateKeyException) {
            return error(HttpStatus.CONFLICT, DUPLICATE_ENTRY);
        }
        if (exception.getMostSpecificCause() instanceof SQLException cause) {
            String state = cause.getSQLState();
            String conflict = state == null ? null : IDENTITY_CONFLICTS.get(state);
            if (conflict != null) {
                return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(new ApiError(HttpStatus.CONFLICT.value(), true, conflict, existingApplicant(cause)));
            }
            if (SQL_STATE_INVALID_IDENTITY.equals(cause.getSQLState())) {
                return error(HttpStatus.BAD_REQUEST, INCOMPLETE_IDENTITY);
            }
            if (SQL_STATE_NO_DATA_FOUND.equals(cause.getSQLState())) {
                return error(HttpStatus.NOT_FOUND, APPLICANT_NOT_FOUND);
            }
        }
        log.error(DATABASE_ERROR_LOG, exception.getClass().getSimpleName());
        return error(HttpStatus.INTERNAL_SERVER_ERROR, DATABASE_ERROR);
    }

    private UUID existingApplicant(SQLException cause) {
        if (cause instanceof PSQLException postgres && postgres.getServerErrorMessage() != null) {
            String detail = postgres.getServerErrorMessage().getDetail();
            return detail == null ? null : Input.uuidOrNull(detail);
        }
        return null;
    }

    private ResponseEntity<ApiError> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(new ApiError(status.value(), message));
    }
}
