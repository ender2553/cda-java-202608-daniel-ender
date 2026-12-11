package com.peerpay.controller;

import com.peerpay.dto.AdminUserView;
import com.peerpay.dto.AuditView;
import com.peerpay.dto.PageResponse;
import com.peerpay.security.CurrentUser;
import com.peerpay.service.AdminService;
import com.peerpay.service.UserQueryService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Administration (FR-14, FR-18, FR-27, FR-29). The URL rule in SecurityConfig keeps non-admins out of /api/admin/**.
 */
@RestController
@RequestMapping("/api/admin")
// The second lock, on purpose (defense in depth, T22): this annotation backs up the URL rule in SecurityConfig.
// If someone loosens one of the two, the other still holds.
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final UserQueryService userQueryService;
    private final AdminService adminService;
    private final CurrentUser currentUser;

    public AdminController(UserQueryService userQueryService, AdminService adminService, CurrentUser currentUser) {
        this.userQueryService = userQueryService;
        this.adminService = adminService;
        this.currentUser = currentUser;
    }

    /** Lists and searches users. The response type has no password or hash field (FR-18, T37). */
    @GetMapping("/users")
    public PageResponse<AdminUserView> listUsers(@RequestParam(name = "q", defaultValue = "") String q,
                                                 @RequestParam(name = "page", defaultValue = "0") int page) {
        return userQueryService.listUsers(q, page);
    }

    /** Freeze a USER (FR-27). The admin is the token's user; the path id is the target. 204 on success. */
    @PostMapping("/users/{id}/freeze")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void freeze(@PathVariable("id") long id) {
        adminService.setFrozen(currentUser.id(), id, true);
    }

    @PostMapping("/users/{id}/unfreeze")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unfreeze(@PathVariable("id") long id) {
        adminService.setFrozen(currentUser.id(), id, false);
    }

    /** The audit log, newest first, filterable by action and actor handle (FR-29). */
    @GetMapping("/audit")
    public PageResponse<AuditView> audit(@RequestParam(name = "action", defaultValue = "") String action,
                                         @RequestParam(name = "actor", defaultValue = "") String actor,
                                         @RequestParam(name = "page", defaultValue = "0") int page) {
        return adminService.auditPage(action, actor, page);
    }
}
