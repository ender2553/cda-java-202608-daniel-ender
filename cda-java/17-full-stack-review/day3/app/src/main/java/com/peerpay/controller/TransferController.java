package com.peerpay.controller;

import com.peerpay.dto.TransactionView;
import com.peerpay.dto.TransferRequest;
import com.peerpay.security.CurrentUser;
import com.peerpay.service.TransferService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Send money (FR-21, FR-22). Thin: bind, validate, call. The sender is the token's user; the key must be a UUID header. */
@RestController
@RequestMapping("/api/transfers")
@PreAuthorize("hasRole('USER')")
public class TransferController {

    private final TransferService transferService;
    private final CurrentUser currentUser;

    public TransferController(TransferService transferService, CurrentUser currentUser) {
        this.transferService = transferService;
        this.currentUser = currentUser;
    }

    @PostMapping
    public ResponseEntity<TransactionView> send(@RequestHeader("Idempotency-Key") UUID key,
                                                @Valid @RequestBody TransferRequest request) {
        return MoneyResponses.of(transferService.transfer(
                currentUser.id(), key, request.recipientHandle(), request.amount(), request.memo()));
    }
}
