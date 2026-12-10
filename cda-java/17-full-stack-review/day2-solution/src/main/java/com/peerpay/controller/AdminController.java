package com.peerpay.controller;

import com.peerpay.dto.AdminUserView;
import com.peerpay.dto.PageResponse;
import com.peerpay.service.UserQueryService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Administration (FR-14, FR-18). The URL rule in SecurityConfig keeps non-admins out of /api/admin/**.
 */
@RestController
@RequestMapping("/api/admin")
// The second lock, on purpose (defense in depth, T22): this annotation backs up the URL rule in SecurityConfig.
// If someone loosens one of the two, the other still holds.
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final UserQueryService userQueryService;

    public AdminController(UserQueryService userQueryService) {
        this.userQueryService = userQueryService;
    }

    /** Lists and searches users. The response type has no password or hash field (FR-18, T37). */
    @GetMapping("/users")
    public PageResponse<AdminUserView> listUsers(@RequestParam(name = "q", defaultValue = "") String q,
                                                 @RequestParam(name = "page", defaultValue = "0") int page) {
        return userQueryService.listUsers(q, page);
    }
}
