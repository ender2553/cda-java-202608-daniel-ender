package com.peerpay.repository;

import com.peerpay.domain.AppUser;
import com.peerpay.domain.Role;
import com.peerpay.domain.UserCredentials;
import com.peerpay.dto.UserSummary;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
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

    /** Turns one result row into an AppUser. Reads columns by name. Never selects password_hash: only findCredentials does (T7, T37). */
    private static final RowMapper<AppUser> USER_MAPPER = (rs, rowNum) -> new AppUser(
            rs.getLong("id"),
            rs.getString("handle"),
            rs.getString("first_name"),
            rs.getString("last_name"),
            rs.getString("email"),
            Role.valueOf(rs.getString("role")),
            rs.getBoolean("frozen"),
            rs.getObject("created_at", OffsetDateTime.class).toInstant());

    /** The one query result that carries the password hash. Only AuthService may use it (T7). */
    private static final RowMapper<UserCredentials> CREDENTIALS_MAPPER = (rs, rowNum) -> {
        OffsetDateTime lockedUntil = rs.getObject("locked_until", OffsetDateTime.class);
        return new UserCredentials(
                rs.getLong("id"),
                rs.getString("handle"),
                rs.getString("password_hash"),
                Role.valueOf(rs.getString("role")),
                rs.getBoolean("frozen"),
                lockedUntil == null ? null : lockedUntil.toInstant());
    };

    /** Search results carry the first LETTER of the last name only; the full last name never leaves the database (T24). */
    private static final RowMapper<UserSummary> SUMMARY_MAPPER = (rs, rowNum) -> new UserSummary(
            rs.getString("handle"),
            rs.getString("first_name"),
            rs.getString("last_initial"));

    private final NamedParameterJdbcTemplate jdbc;

    public UserRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Inserts one user and returns it. A duplicate handle or email (any letter case) makes the
     * unique index raise DuplicateKeyException: we never check first and then insert (race).
     */
    public AppUser insert(String handle, String firstName, String lastName, String email, String passwordHash) {
        String sql = """
                INSERT INTO app_user (handle, first_name, last_name, email, password_hash, role)
                VALUES (:handle, :firstName, :lastName, :email, :passwordHash, :role)
                RETURNING id, handle, first_name, last_name, email, role, frozen, created_at
                """;
        var params = new MapSqlParameterSource()
                .addValue("handle", handle)
                .addValue("firstName", firstName)
                .addValue("lastName", lastName)
                .addValue("email", email)
                .addValue("passwordHash", passwordHash)
                .addValue("role", Role.USER.name()); // FR-07: the role is a constant, never from the request
        return jdbc.queryForObject(sql, params, USER_MAPPER);
    }

    /** One user by id, without the hash. Used for "who am I" (the id comes from the token, never the request). */
    public Optional<AppUser> findById(long id) {
        String sql = """
                SELECT id, handle, first_name, last_name, email, role, frozen, created_at
                FROM app_user
                WHERE id = :id
                """;
        return jdbc.query(sql, new MapSqlParameterSource("id", id), USER_MAPPER).stream().findFirst();
    }

    /** A USER by handle, any letter case (the unique index is on lower(handle)). Admins never match: nobody pays or asks an admin. */
    public Optional<AppUser> findUserByHandle(String handle) {
        String sql = """
                SELECT id, handle, first_name, last_name, email, role, frozen, created_at
                FROM app_user
                WHERE lower(handle) = lower(:handle) AND role = 'USER'
                """;
        return jdbc.query(sql, new MapSqlParameterSource("handle", handle), USER_MAPPER).stream().findFirst();
    }

    /**
     * Freeze or unfreeze one USER. Zero rows means "no such user" or "that is an admin" (the caller tells them
     * apart). Column-level grant: the app role may update frozen and nothing else on this table (T4).
     */
    public boolean setFrozen(long id, boolean frozen) {
        String sql = """
                UPDATE app_user SET frozen = :frozen
                WHERE id = :id AND role = 'USER'
                """;
        return jdbc.update(sql, new MapSqlParameterSource().addValue("frozen", frozen).addValue("id", id)) == 1;
    }

    /** Login lookup, case-insensitive on the handle (the unique index is on lower(handle)). The only query that reads the hash. */
    public Optional<UserCredentials> findCredentials(String handle) {
        String sql = """
                SELECT id, handle, password_hash, role, frozen, locked_until
                FROM app_user
                WHERE lower(handle) = lower(:handle)
                """;
        return jdbc.query(sql, new MapSqlParameterSource("handle", handle), CREDENTIALS_MAPPER).stream().findFirst();
    }

    /**
     * Counts one failed login and, on the 5th in a row, locks the account for 5 minutes. Returns true
     * when THIS statement set the lock (T21).
     * One statement does the read, the decision and the write, so two simultaneous wrong guesses
     * cannot both read "3" and both write "4": the database serializes them on the row.
     * Every right-hand side sees the OLD row, so both CASE expressions test the same count.
     */
    public boolean recordFailure(long userId) {
        String sql = """
                UPDATE app_user
                SET failed_login_count = CASE WHEN failed_login_count + 1 >= 5 THEN 0
                                              ELSE failed_login_count + 1 END,
                    locked_until       = CASE WHEN failed_login_count + 1 >= 5 THEN now() + interval '5 minutes'
                                              ELSE locked_until END,
                    last_failed_at     = now()
                WHERE id = :id
                RETURNING failed_login_count
                """;
        Integer countAfter = jdbc.queryForObject(sql, new MapSqlParameterSource("id", userId), Integer.class);
        // The counter is reset to 0 only at the moment the lock is set, so 0 here means "this statement locked it".
        // We do NOT RETURN locked_until and test "is it in the future?": a failure that waited on the row lock
        // while another statement set the lock would see that future time too, and would write a second LOCKOUT
        // audit row. The count tells exactly which statement did the locking.
        return countAfter != null && countAfter == 0;
    }

    /**
     * A correct password clears the counter and any expired lock. Known race: a wrong guess that lands between
     * the password check and this UPDATE is wiped with the rest of the counter, so it is not counted. That needs
     * a successful login by the real owner at the same instant, so it buys an attacker at most one extra guess
     * per such login. Accepted and documented rather than fixed with a heavier lock.
     */
    public void resetFailures(long userId) {
        String sql = """
                UPDATE app_user
                SET failed_login_count = 0, locked_until = NULL
                WHERE id = :id
                """;
        jdbc.update(sql, new MapSqlParameterSource("id", userId));
    }

    /**
     * Handle prefix search for "Find people" (FR-17). USER rows only, so nobody can look up or pay an admin.
     * The text is escaped for LIKE and the SQL says ESCAPE, so %, _ and the backslash are plain letters (T5).
     * Never selects the email, the hash or the full last name (T24).
     */
    public List<UserSummary> searchByHandlePrefix(String text, int limit) {
        String sql = """
                SELECT handle, first_name, left(last_name, 1) AS last_initial
                FROM app_user
                WHERE role = 'USER' AND lower(handle) LIKE :pattern ESCAPE '\\'
                ORDER BY lower(handle)
                LIMIT :limit
                """;
        var params = new MapSqlParameterSource()
                .addValue("pattern", escapeLike(text.toLowerCase(Locale.ROOT)) + "%")
                .addValue("limit", limit);
        return jdbc.query(sql, params, SUMMARY_MAPPER);
    }

    /**
     * Admin list and search (FR-18): handle, name or email contains the text. One page plus one extra
     * row, so the caller can tell whether there is a next page. Reads through USER_MAPPER, so the
     * password hash is never selected (T37).
     */
    public List<AppUser> searchForAdmin(String text, int limit, long offset) {
        String sql = """
                SELECT id, handle, first_name, last_name, email, role, frozen, created_at
                FROM app_user
                WHERE lower(handle)     LIKE :pattern ESCAPE '\\'
                   OR lower(first_name) LIKE :pattern ESCAPE '\\'
                   OR lower(last_name)  LIKE :pattern ESCAPE '\\'
                   OR lower(email)      LIKE :pattern ESCAPE '\\'
                ORDER BY id
                LIMIT :limit OFFSET :offset
                """;
        var params = new MapSqlParameterSource()
                .addValue("pattern", "%" + escapeLike(text.toLowerCase(Locale.ROOT)) + "%")
                .addValue("limit", limit)
                .addValue("offset", offset);
        return jdbc.query(sql, params, USER_MAPPER);
    }

    /** Makes user text literal inside LIKE: the escape character first, then the two wildcards. */
    static String escapeLike(String text) {
        return text.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
