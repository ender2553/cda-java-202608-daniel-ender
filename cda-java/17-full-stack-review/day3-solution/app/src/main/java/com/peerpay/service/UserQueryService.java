package com.peerpay.service;

import com.peerpay.domain.AppUser;
import com.peerpay.dto.AdminUserView;
import com.peerpay.dto.MeResponse;
import com.peerpay.dto.PageResponse;
import com.peerpay.dto.UserSummary;
import com.peerpay.error.ApiException;
import com.peerpay.repository.UserRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Read-only user lookups: who am I, handle search, admin list (FR-17, FR-18). */
@Service
public class UserQueryService {

    /** Fixed by the server so a client cannot ask for everything at once (Architecture 3.1). */
    static final int PAGE_SIZE = 20;
    static final int SEARCH_MAX_RESULTS = 10;
    private static final int MAX_PAGE = 100_000; // keeps page * size far from overflow

    private final UserRepository userRepository;

    public UserQueryService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /** The caller, by the id taken from the token. A token for a user that no longer exists is just an invalid session. */
    @Transactional(readOnly = true)
    public MeResponse me(long userId) {
        AppUser user = userRepository.findById(userId).orElseThrow(
                () -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "Authentication is required."));
        return new MeResponse(user.id(), user.handle(), user.firstName(), user.role(), user.frozen());
    }

    /** Handle prefix search: 2 to 20 characters, at most 10 results, USER rows only (FR-17). */
    @Transactional(readOnly = true)
    public List<UserSummary> searchHandles(String q) {
        if (q == null || q.length() < 2 || q.length() > 20 || q.indexOf('\0') >= 0) {
            // No character-set rule: "%" and "_" must search as plain letters (FR-17, escaped in the repository).
            // The NUL character is refused here because PostgreSQL cannot store or compare it (it would be a 500).
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED",
                    "Search for 2 to 20 characters.");
        }
        return userRepository.searchByHandlePrefix(q, SEARCH_MAX_RESULTS);
    }

    /** Admin user list and search (FR-18). The page is clamped, never trusted. No password hash is ever selected. */
    @Transactional(readOnly = true)
    public PageResponse<AdminUserView> listUsers(String q, int page) {
        String text = q == null ? "" : q;
        if (text.length() > 100 || text.indexOf('\0') >= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Search text is too long or not valid.");
        }
        int safePage = Math.max(0, Math.min(page, MAX_PAGE));
        // One extra row tells us whether a next page exists.
        List<AppUser> rows = userRepository.searchForAdmin(text, PAGE_SIZE + 1, (long) safePage * PAGE_SIZE);
        boolean hasNext = rows.size() > PAGE_SIZE;
        List<AdminUserView> items = rows.stream().limit(PAGE_SIZE).map(user -> new AdminUserView(
                user.id(), user.handle(), user.firstName(), user.lastName(), user.email(),
                user.role(), user.frozen(), user.createdAt())).toList();
        return new PageResponse<>(items, safePage, hasNext);
    }
}
