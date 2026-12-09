package com.harborft.tvs.web;

import com.harborft.tvs.domain.Transaction;
import com.harborft.tvs.domain.ValidationResponse;
import com.harborft.tvs.service.ValidationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST endpoints for validating transactions and reading the audit trail.
 *
 * <p>SECURITY: {@code @Valid} enforces Bean Validation on the request body at the
 * boundary before any business logic runs — malformed input is rejected with 400 and
 * never reaches the engine or persistence. Keep the {@code @Valid} annotation when you
 * implement the body.</p>
 *
 * <p>The endpoint mappings and signatures are provided. TODO (apprentice): wire each
 * handler to the {@link ValidationService}.</p>
 */
@RestController
@RequestMapping("/api")
public class ValidationController {

    private final ValidationService validationService;

    public ValidationController(ValidationService validationService) {
        this.validationService = validationService;
    }

    @PostMapping("/validate")
    public ResponseEntity<ValidationResponse> validate(@Valid @RequestBody Transaction transaction) {
        // SECURITY: @Valid above is the boundary input-validation gate (fail-closed via 400).
        // TODO: delegate to validationService.validate(transaction) and return 200 with the result.
        return ResponseEntity.ok(validationService.validate(transaction));
    }

    @GetMapping("/decisions")
    public ResponseEntity<List<DecisionDto>> decisions() {
        // TODO: map validationService.getDecisions() to DecisionDto and return 200.
        //  Until implemented, return an empty list (a safe default).
        return ResponseEntity.ok(List.of());
    }
}
