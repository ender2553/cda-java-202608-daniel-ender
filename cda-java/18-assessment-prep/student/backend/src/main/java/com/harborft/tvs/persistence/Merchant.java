package com.harborft.tvs.persistence;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

import java.util.HashSet;
import java.util.Set;

/**
 * Merchant configuration used by validation rules. Seeded for tests/dev.
 * Holds the per-merchant allowed-currency list.
 */
@Entity
@Table(name = "merchant")
public class Merchant {

    @Id
    @Column(name = "merchant_id", nullable = false, length = 64)
    private String merchantId;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "merchant_currency", joinColumns = @JoinColumn(name = "merchant_id"))
    @Column(name = "currency", length = 3)
    private Set<String> allowedCurrencies = new HashSet<>();

    protected Merchant() {
    }

    public Merchant(String merchantId, Set<String> allowedCurrencies) {
        this.merchantId = merchantId;
        this.allowedCurrencies = new HashSet<>(allowedCurrencies);
    }

    public String getMerchantId() {
        return merchantId;
    }

    public Set<String> getAllowedCurrencies() {
        return allowedCurrencies;
    }
}
