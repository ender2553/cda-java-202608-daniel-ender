package com.harborft.tvs.web;

import jakarta.validation.constraints.NotNull;

/**
 * Request body for {@code PUT /api/rules/{id}}: { "enabled": boolean }.
 */
public class RuleUpdateRequest {

    @NotNull(message = "enabled is required")
    private Boolean enabled;

    public RuleUpdateRequest() {
    }

    public RuleUpdateRequest(Boolean enabled) {
        this.enabled = enabled;
    }

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }
}
