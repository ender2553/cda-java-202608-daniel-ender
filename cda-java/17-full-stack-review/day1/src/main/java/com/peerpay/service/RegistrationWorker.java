package com.peerpay.service;

import com.peerpay.domain.AppUser;
import com.peerpay.domain.AuditAction;
import com.peerpay.dto.RegisterRequest;
import com.peerpay.repository.AccountRepository;
import com.peerpay.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The transactional half of registration: user, account and success audit commit together
 * or not at all. It receives the finished hash, so no BCrypt work happens inside the transaction. A separate bean from RegistrationService so calls always go through
 * the transaction proxy (Architecture 4.5).
 */
@Service
public class RegistrationWorker {

    private final UserRepository userRepository;
    private final AccountRepository accountRepository;
    private final AuditService auditService;

    public RegistrationWorker(UserRepository userRepository,
                              AccountRepository accountRepository, AuditService auditService) {
        this.userRepository = userRepository;
        this.accountRepository = accountRepository;
        this.auditService = auditService;
    }

    // TODO D1-L07: transaction boundary
    // add the transaction annotation here
    public AppUser register(RegisterRequest request, String passwordHash) {
        // TODO D1-L08: RegistrationWorker.register
        throw new UnsupportedOperationException("TODO D1-L08");
    }
}
