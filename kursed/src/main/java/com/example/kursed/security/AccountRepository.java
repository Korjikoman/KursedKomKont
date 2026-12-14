package com.example.kursed.security;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ResultSetExtractor;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class AccountRepository {
    private final JdbcTemplate jdbc;

    private static final String SELECT_ACCOUNT = """
        SELECT a.account_id, a.login, a.password_hash, a.applicant_id, r.role_name, r.permission
        FROM public.user_account a
        JOIN public.user_role r USING (account_id)
        """;
    private static final String SELECT_ACCOUNT_BY_LOGIN = SELECT_ACCOUNT + "WHERE a.login = ? ORDER BY r.role_name";
    private static final String SELECT_ACCOUNT_BY_ID = SELECT_ACCOUNT + "WHERE a.account_id = ? ORDER BY r.role_name";

    private static final String INSERT_ACCOUNT_IF_MISSING = """
        WITH created_account AS (
            INSERT INTO public.user_account (login, password_hash, applicant_id)
            VALUES (?, ?, ?)
            ON CONFLICT (login) DO NOTHING
            RETURNING account_id
        )
        INSERT INTO public.user_role (account_id, role_name, permission)
        SELECT account_id, ?, 'READ_WRITE' FROM created_account
        """;

    private static final String ENABLE_PREPARED_ACCOUNTS = """
        UPDATE public.user_account SET password_hash = ? WHERE password_hash = ?
        """;
    private static final String DISABLED_ACCOUNT_HASH =
        "{bcrypt}$2a$10$mvpXQ/Yn8tfM03O2w8JpTOZs.f3NQRJlyMFHfVWrFhms.jv2iqiXe";

    private static final String COLUMN_ACCOUNT_ID = "account_id";
    private static final String COLUMN_LOGIN = "login";
    private static final String COLUMN_PASSWORD_HASH = "password_hash";
    private static final String COLUMN_APPLICANT_ID = "applicant_id";
    private static final String COLUMN_ROLE_NAME = "role_name";
    private static final String COLUMN_PERMISSION = "permission";

    private static final ResultSetExtractor<Optional<Credentials>> ACCOUNT = rs -> {
        if (!rs.next()) {
            return Optional.empty();
        }
        UUID accountId = rs.getObject(COLUMN_ACCOUNT_ID, UUID.class);
        String storedLogin = rs.getString(COLUMN_LOGIN);
        String passwordHash = rs.getString(COLUMN_PASSWORD_HASH);
        UUID applicantId = rs.getObject(COLUMN_APPLICANT_ID, UUID.class);
        List<AssignedRole> roles = new ArrayList<>();
        do {
            roles.add(new AssignedRole(Role.valueOf(rs.getString(COLUMN_ROLE_NAME)),
                Permission.valueOf(rs.getString(COLUMN_PERMISSION))));
        } while (rs.next());
        return Optional.of(new Credentials(accountId, storedLogin, passwordHash, applicantId, List.copyOf(roles)));
    };

    public Optional<Credentials> findActive(String login) {
        return jdbc.query(SELECT_ACCOUNT_BY_LOGIN, ACCOUNT, login);
    }

    public Optional<Credentials> findActive(UUID accountId) {
        return jdbc.query(SELECT_ACCOUNT_BY_ID, ACCOUNT, accountId);
    }

    public void addIfMissing(String login, String hash, UUID applicantId, Role role) {
        // Аккаунт и первая роль создаются атомарно одним запросом.
        jdbc.update(INSERT_ACCOUNT_IF_MISSING, login, hash, applicantId, role.name());
    }

    void enablePreparedAccounts(String hash) {
        jdbc.update(ENABLE_PREPARED_ACCOUNTS, hash, DISABLED_ACCOUNT_HASH);
    }
}
