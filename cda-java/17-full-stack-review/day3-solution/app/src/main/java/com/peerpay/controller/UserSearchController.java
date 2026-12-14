package com.peerpay.controller;

import com.peerpay.dto.UserSummary;
import com.peerpay.service.UserQueryService;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** "Find people" (FR-17). Signed-in USERs only; results hold a handle, a first name and a last initial, nothing more (T24). */
@RestController
@RequestMapping("/api/users")
@PreAuthorize("hasRole('USER')")
public class UserSearchController {

    private final UserQueryService userQueryService;

    public UserSearchController(UserQueryService userQueryService) {
        this.userQueryService = userQueryService;
    }

    @GetMapping("/search")
    public List<UserSummary> search(@RequestParam("q") String q) {
        return userQueryService.searchHandles(q);
    }
}
