package com.peerpay.controller;

import com.peerpay.dto.TransactionView;
import com.peerpay.service.TransferOutcome;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

/** The one place that turns a money outcome into HTTP: 201 for a new payment, 200 plus a header for a replay (Architecture 4.3). */
final class MoneyResponses {

    static final String REPLAY_HEADER = "Idempotent-Replay";

    private MoneyResponses() {
    }

    static ResponseEntity<TransactionView> of(TransferOutcome outcome) {
        if (outcome.replay()) {
            return ResponseEntity.ok().header(REPLAY_HEADER, "true").body(outcome.view());
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(outcome.view());
    }
}
