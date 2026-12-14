package com.harborft.tvs.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * SECURITY: derived/JPQL queries only — no string-concatenated SQL, so account
 * lookups cannot be subverted by injection in the supplied accountId.
 */
public interface AccountRepository extends JpaRepository<Account, String> {

    Optional<Account> findByAccountId(String accountId);
}
