package com.peerpay.controller;

import com.peerpay.dto.TopUpRequest;
import com.peerpay.dto.TransactionView;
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

/** Add money from the simulated bank (FR-20, FR-22). The request has an amount and nothing else: no balance field exists to tamper with. */
@RestController
@RequestMapping("/api/topups")
@PreAuthorize("hasRole('USER')")
public class TopUpController {

    private final TransferService transferService;
    private final CurrentUser currentUser;

    public TopUpController(TransferService transferService, CurrentUser currentUser) {
        this.transferService = transferService;
        this.currentUser = currentUser;
    }

    @PostMapping
    public ResponseEntity<TransactionView> topUp(@RequestHeader("Idempotency-Key") UUID key,
                                                 @Valid @RequestBody TopUpRequest request) {
        return MoneyResponses.of(transferService.topUp(currentUser.id(), key, request.amount()));
    }
}
