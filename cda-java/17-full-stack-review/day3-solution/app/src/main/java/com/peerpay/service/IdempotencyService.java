package com.peerpay.service;

import com.peerpay.domain.IdempotencyRecord;
import com.peerpay.error.ApiException;
import com.peerpay.repository.IdempotencyRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.OptionalLong;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Makes a retry or a double-click harmless (FR-22, Architecture 4.3). Called from inside the worker's transaction:
 * the claim row commits or rolls back together with the money it protects, so a failed attempt never "burns" a key.
 */
@Service
public class IdempotencyService {

    private final IdempotencyRepository repository;

    public IdempotencyService(IdempotencyRepository repository) {
        this.repository = repository;
    }

    /**
     * SHA-256 (hex) of "operation | counterparty | amount to 2 decimals | memo". Same words, same fingerprint, so a
     * retry matches; a different amount, person or memo does not (T34). The key is already scoped to the user by the primary key.
     */
    public static String fingerprint(String operation, String counterparty, BigDecimal amount, String memo) {
        String text = operation + "|"
                + (counterparty == null ? "" : counterparty.toLowerCase(Locale.ROOT)) + "|"
                + (amount == null ? "" : amount.setScale(2, RoundingMode.UNNECESSARY).toPlainString()) + "|"
                + (memo == null ? "" : memo);
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is part of every Java runtime", e);
        }
    }

    /**
     * The FIRST database action of every send, top-up and accept. Empty means "this key is ours: carry on". A
     * value is a replay: the id of the ledger row the original request created. Claiming first means a replay
     * returns the original result even if the world has changed since (recipient frozen, balance lower) (T33).
     */
    public OptionalLong claim(long userId, UUID key, String operation, String fingerprint) {
        if (repository.tryInsert(userId, key, operation, fingerprint)) {
            return OptionalLong.empty(); // we own the key
        }
        // Someone claimed it first (maybe a request that was still running: the insert waited for it to commit).
        IdempotencyRecord existing = repository.find(userId, key)
                .orElseThrow(() -> new IllegalStateException("Idempotency claim vanished"));
        if (!existing.operation().equals(operation) || !existing.fingerprint().equals(fingerprint)) {
            // Same key, different request: refuse and change nothing (T34).
            throw new ApiException(HttpStatus.CONFLICT, "IDEMPOTENCY_KEY_REUSED",
                    "This key was already used for a different request.");
        }
        if (existing.transactionId() == null) {
            throw new IllegalStateException("Committed idempotency claim without a transaction");
        }
        return OptionalLong.of(existing.transactionId()); // replay: the original result, no new money moves
    }

    /** Ties the claim to the ledger row, in the same transaction. */
    public void link(long userId, UUID key, long transactionId) {
        repository.linkTransaction(userId, key, transactionId);
    }
}
