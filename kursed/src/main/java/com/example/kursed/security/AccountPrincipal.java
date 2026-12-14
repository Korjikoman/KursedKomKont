package com.example.kursed.security;

import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

public class AccountPrincipal extends User {
    private static final String ROLE_AUTHORITY_PREFIX = "ROLE_";
    private static final String AUTHORITY_SEPARATOR = "_";

    private final UUID accountId;
    private final UUID applicantId;
    private final List<AssignedRole> roles;

    public AccountPrincipal(Credentials account) {
        super(account.login(), account.passwordHash(), AuthorityUtils.createAuthorityList(
            account.roles().stream().flatMap(assignment -> Stream.of(
                ROLE_AUTHORITY_PREFIX + assignment.role().name(),
                assignment.role().name() + AUTHORITY_SEPARATOR + assignment.permission().name()
            )).toArray(String[]::new)));
        accountId = account.accountId();
        applicantId = account.applicantId();
        roles = List.copyOf(account.roles());
    }

    public UUID accountId() {
        return accountId;
    }

    public UUID applicantId() {
        return applicantId;
    }

    public List<AssignedRole> roles() {
        return roles;
    }
}
