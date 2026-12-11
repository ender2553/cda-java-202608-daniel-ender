package com.harborft.tvs.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RuleConfigRepository extends JpaRepository<RuleConfig, String> {

    Optional<RuleConfig> findById(String id);
}
