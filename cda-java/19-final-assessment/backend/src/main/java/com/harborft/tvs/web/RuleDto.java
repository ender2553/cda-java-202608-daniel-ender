package com.harborft.tvs.web;

import com.harborft.tvs.persistence.RuleConfig;

/**
 * Read DTO for {@code GET /api/rules} and {@code PUT /api/rules/{id}}: { id, name, enabled }.
 */
public class RuleDto {

    private final String id;
    private final String name;
    private final boolean enabled;

    public RuleDto(String id, String name, boolean enabled) {
        this.id = id;
        this.name = name;
        this.enabled = enabled;
    }

    public static RuleDto from(RuleConfig config) {
        return new RuleDto(config.getId(), config.getName(), config.isEnabled());
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public boolean isEnabled() {
        return enabled;
    }
}
