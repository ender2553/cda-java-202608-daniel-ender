package com.harborft.tvs.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Persisted enable/disable state for a validation rule, exposed via {@code /api/rules}.
 * {@code id} is the rule's stable code (matches the Rule implementation's id()).
 */
@Entity
@Table(name = "rule_config")
public class RuleConfig {

    @Id
    @Column(name = "id", nullable = false, length = 64)
    private String id;

    @Column(name = "name", nullable = false, length = 128)
    private String name;

    @Column(name = "enabled", nullable = false)
    private boolean enabled;

    protected RuleConfig() {
    }

    public RuleConfig(String id, String name, boolean enabled) {
        this.id = id;
        this.name = name;
        this.enabled = enabled;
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

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
}
