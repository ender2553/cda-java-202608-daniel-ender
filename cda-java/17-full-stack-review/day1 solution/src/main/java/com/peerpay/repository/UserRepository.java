package com.peerpay.repository;

import com.peerpay.domain.AppUser;
import com.peerpay.domain.Role;
import java.time.OffsetDateTime;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * SQL for app_user. Every value is a named bind parameter (:name): the driver sends
 * values separately from the SQL text, so input can never become SQL (FR-04, T5).
 */
@Repository
public class UserRepository {

    /** Turns one result row into an AppUser. Reads columns by name. Never selects password_hash (the app role may not read it, see 02-grants.sql). */
    private static final RowMapper<AppUser> USER_MAPPER = (rs, rowNum) -> new AppUser(
            rs.getLong("id"),
            rs.getString("handle"),
            rs.getString("first_name"),
            rs.getString("last_name"),
            rs.getString("email"),
            Role.valueOf(rs.getString("role")),
            rs.getBoolean("frozen"),
            rs.getObject("created_at", OffsetDateTime.class).toInstant());

    private final NamedParameterJdbcTemplate jdbc;

    public UserRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Inserts one user and returns it. A duplicate handle or email (any letter case) makes the
     * unique index raise DuplicateKeyException: we never check first and then insert (race).
     */
    public AppUser insert(String handle, String firstName, String lastName, String email, String passwordHash) {
        // TODONE D1-L01: UserRepository.insert
        String sql = """
                        INSERT INTO app_user(handle, first_name, last_name, email, password_hash, role)
                        VALUES (:handle, :firstName, :lastName, :email, :passwordHash, :role)
                        RETURNING id, handle, first_name, last_name,email, role, frozen, created_at
                     """;
        var params = new MapSqlParameterSource()
                .addValue("handle", handle)
                .addValue("firstName", firstName)
                .addValue("lastName", lastName)
                .addValue("email", email)
                .addValue("passwordHash", passwordHash)
                .addValue("role", Role.USER.name());
        return jdbc.queryForObject(sql, params, USER_MAPPER);

    }
}
