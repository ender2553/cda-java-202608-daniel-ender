package com.peerpay.controller;

import com.peerpay.dto.CreateRequestRequest;
import com.peerpay.dto.MoneyRequestView;
import com.peerpay.dto.PageResponse;
import com.peerpay.dto.TransactionView;
import com.peerpay.security.CurrentUser;
import com.peerpay.service.MoneyRequestService;
import com.peerpay.service.TransferService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Money requests (FR-23 to FR-25). The path id names the request, never the caller: who is acting always comes
 * from CurrentUser, and the service checks the id against that user (T23, T35).
 */
@RestController
@RequestMapping("/api/requests")
@PreAuthorize("hasRole('USER')")
public class MoneyRequestController {

    private final MoneyRequestService moneyRequestService;
    private final TransferService transferService;
    private final CurrentUser currentUser;

    public MoneyRequestController(MoneyRequestService moneyRequestService, TransferService transferService,
                                  CurrentUser currentUser) {
        this.moneyRequestService = moneyRequestService;
        this.transferService = transferService;
        this.currentUser = currentUser;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MoneyRequestView create(@Valid @RequestBody CreateRequestRequest request) {
        return moneyRequestService.create(currentUser.id(), request.payerHandle(), request.amount(), request.memo());
    }

    @GetMapping
    public PageResponse<MoneyRequestView> list(@RequestParam(name = "box", defaultValue = "all") String box,
                                               @RequestParam(name = "page", defaultValue = "0") int page) {
        return moneyRequestService.list(currentUser.id(), box, page);
    }

    @PostMapping("/{id}/accept")
    public ResponseEntity<TransactionView> accept(@PathVariable("id") long id,
                                                  @RequestHeader("Idempotency-Key") UUID key) {
        return MoneyResponses.of(transferService.acceptRequest(currentUser.id(), id, key));
    }

    @PostMapping("/{id}/decline")
    public MoneyRequestView decline(@PathVariable("id") long id) {
        return moneyRequestService.decline(currentUser.id(), id);
    }

    @PostMapping("/{id}/cancel")
    public MoneyRequestView cancel(@PathVariable("id") long id) {
        return moneyRequestService.cancel(currentUser.id(), id);
    }
}
