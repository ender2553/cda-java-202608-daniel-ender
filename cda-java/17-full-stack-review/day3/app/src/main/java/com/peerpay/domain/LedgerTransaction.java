package com.peerpay.domain;

import java.math.BigDecimal;
import java.time.Instant;

/** One row of ledger_transaction. Ledger rows are never edited (the app role has no UPDATE here). */
public record LedgerTransaction(
        long id,
        TxType type,
        Long senderAccountId,
        long recipientAccountId,
        String sourceLabel,
        BigDecimal amount,
        String memo,
        Long requestId,
        Instant createdAt) {
}
