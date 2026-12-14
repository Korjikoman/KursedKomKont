package com.example.kursed.admissions.controller.impl;

import com.example.kursed.admissions.controller.DocumentController;
import com.example.kursed.admissions.dto.*;
import com.example.kursed.admissions.service.DocumentService;
import com.example.kursed.admissions.service.EnrollmentService;
import com.example.kursed.common.MessageResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class DocumentControllerImpl implements DocumentController {
    private static final String STUDENT_EXPELLED = "Доступ студента прекращён";
    private final DocumentService documents;
    private final EnrollmentService enrollment;

    @Override
    public RegisterResponseDto register(Profile request) {
        return documents.register(request);
    }

    @Override
    public ApplicantEditProfile getEditProfile(UUID applicantId) {
        return documents.getEditProfile(applicantId);
    }

    @Override
    public MessageResponse addCertificate(UUID applicantId, Certificate request) {
        return documents.addCertificate(applicantId, request);
    }

    @Override
    public MessageResponse replace(UUID applicantId, Profile request) {
        return documents.replace(applicantId, request, false);
    }

    @Override
    public MessageResponse patch(UUID applicantId, Profile request) {
        return documents.replace(applicantId, request, true);
    }

    @Override
    public EnrollmentResult move(ChangeApplicantStatusDto request) {
        return documents.move(request.applicantId(), request.programId(), request.groupId());
    }

    @Override
    public ExpelStudentDto expel(StudentIdDto request) {
        enrollment.expel(request.studentId());
        return new ExpelStudentDto(STUDENT_EXPELLED, Integer.toString(HttpStatus.OK.value()));
    }

    @Override
    public DeleteResponse deleteApplicant(UUID applicantId) {
        enrollment.deleteApplicant(applicantId);
        return new DeleteResponse(HttpStatus.OK.value());
    }
}
