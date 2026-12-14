package com.example.kursed.admissions.controller.impl;

import com.example.kursed.admissions.controller.AdmissionController;
import com.example.kursed.admissions.dto.AdmissionPriority;
import com.example.kursed.admissions.dto.AdmissionProgram;
import com.example.kursed.admissions.dto.ApplicantSearch;
import com.example.kursed.admissions.dto.ApplicantSearchResult;
import com.example.kursed.admissions.dto.EnrolledStudent;
import com.example.kursed.admissions.dto.EnrollmentGroup;
import com.example.kursed.admissions.service.AdmissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class AdmissionControllerImpl implements AdmissionController {
    private final AdmissionService admissions;

    @Override
    public List<AdmissionProgram> getPrograms() {
        return admissions.getPrograms();
    }

    @Override
    public List<String> getExamSubjects() {
        return admissions.getExamSubjects();
    }

    @Override
    public List<EnrolledStudent> getStudents() {
        return admissions.getStudents();
    }

    @Override
    public List<AdmissionPriority> getPriorities(UUID applicantId) {
        return admissions.getPriorities(applicantId);
    }

    @Override
    public List<EnrollmentGroup> getEnrollmentGroups(UUID applicantId) {
        return admissions.getEnrollmentGroups(applicantId);
    }

    @Override
    public ApplicantSearchResult search(ApplicantSearch request) {
        return admissions.search(request);
    }
}
