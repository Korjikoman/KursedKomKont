package com.example.kursed.admissions.controller.impl;

import com.example.kursed.admissions.controller.DocumentController;
import com.example.kursed.admissions.dto.Certificate;
import com.example.kursed.admissions.dto.Profile;
import com.example.kursed.admissions.service.DocumentService;
import com.example.kursed.common.MessageResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class DocumentControllerImpl implements DocumentController {
    private final DocumentService documents;

    @Override
    public MessageResponse register(Profile request) {
        return documents.register(request);
    }

    @Override
    public MessageResponse addBase(UUID studentId, Profile request) {
        return documents.addBase(studentId, request);
    }

    @Override
    public MessageResponse addCertificate(UUID studentId, Certificate request) {
        return documents.addCertificate(studentId, request);
    }

    @Override
    public MessageResponse replace(UUID studentId, Profile request) {
        return documents.replace(studentId, request, false);
    }

    @Override
    public MessageResponse patch(UUID studentId, Profile request) {
        return documents.replace(studentId, request, true);
    }
}
