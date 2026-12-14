package com.peerpay.service;

import com.peerpay.domain.AppUser;
import com.peerpay.domain.AuditAction;
import com.peerpay.dto.RegisterRequest;
import com.peerpay.error.ApiException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * Entry point for registration. NOT transactional: it calls the worker, and if the worker's
 * transaction rolled back it records the failure afterwards (a failed action rolls back
 * its own work, so the failure is audited after the rollback, Architecture 4.5).
 */
@Service
public class RegistrationService {

    private final RegistrationWorker worker;
    private final AuditService auditService;
    private final PasswordEncoder passwordEncoder;

    public RegistrationService(RegistrationWorker worker, AuditService auditService, PasswordEncoder passwordEncoder) {
        this.worker = worker;
        this.auditService = auditService;
        this.passwordEncoder = passwordEncoder;
    }

    public AppUser register(RegisterRequest request) {
        // Hash BEFORE the transaction opens: BCrypt is slow on purpose and must not hold a pooled DB connection.
        String hash = passwordEncoder.encode(request.password()); // FR-06: only the hash is ever stored
        try {
            return worker.register(request, hash);
        } catch (DuplicateKeyException e) {
            auditService.failure(AuditAction.REGISTER, request.handle(), "DUPLICATE");
            // One generic message: it must not reveal whether the handle or the email was taken (T12).
            throw new ApiException(HttpStatus.CONFLICT, "CONFLICT", "That handle or email is already registered.");
        }
    }
}
