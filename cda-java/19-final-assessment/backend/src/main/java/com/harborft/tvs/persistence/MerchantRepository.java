package com.harborft.tvs.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * SECURITY: derived queries only — parameterized by Spring Data, never concatenated.
 */
public interface MerchantRepository extends JpaRepository<Merchant, String> {

    Optional<Merchant> findByMerchantId(String merchantId);
}
