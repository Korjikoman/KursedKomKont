package com.example.kursed.security;

public enum Role {
    APPLICANT, STUDENT, ADMISSIONS, ACCOUNTANT, ADMIN;

    public boolean isEmployee() {
        return this == ADMISSIONS || this == ACCOUNTANT || this == ADMIN;
    }
}
