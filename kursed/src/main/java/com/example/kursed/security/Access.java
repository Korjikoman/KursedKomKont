package com.example.kursed.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.UUID;

public final class Access {
    private static final String AUTHENTICATION_REQUIRED = "Authentication required";
    private static final String PROFILE_ACCESS_DENIED = "Profile belongs to another account";
    private static final String ROLE_AUTHORITY_PREFIX = "ROLE_";

    private Access() {}

    public static void requireOwnerOrEmployee(UUID applicantId) {
        AccountPrincipal account = currentAccount();
        if (!hasRole(Role.ADMISSIONS) && !hasRole(Role.ADMIN) && !applicantId.equals(account.applicantId())) {
            throw new AccessDeniedException(PROFILE_ACCESS_DENIED);
        }
    }

    public static void requireStudentOwnerOrEmployee(UUID studentAccountId) {
        AccountPrincipal account = currentAccount();
        // Владелец студенческой записи определяется через account_id.
        if (!hasRole(Role.ACCOUNTANT) && !hasRole(Role.ADMIN) && !studentAccountId.equals(account.accountId())) {
            throw new AccessDeniedException(PROFILE_ACCESS_DENIED);
        }
    }

    private static AccountPrincipal currentAccount() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof AccountPrincipal account)) {
            throw new AccessDeniedException(AUTHENTICATION_REQUIRED);
        }
        return account;
    }

    private static boolean hasRole(Role role) {
        return SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
            .anyMatch(authority -> authority.getAuthority().equals(ROLE_AUTHORITY_PREFIX + role.name()));
    }
}
