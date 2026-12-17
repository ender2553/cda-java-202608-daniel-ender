package com.harborft.tvs.web;

import com.harborft.tvs.service.RuleService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST endpoints for listing and toggling validation rules.
 *
 * <p>The endpoint mappings and signatures are provided. TODO (apprentice): wire each
 * handler to the {@link RuleService} and map results to {@link RuleDto}.</p>
 */
@RestController
@RequestMapping("/api/rules")
public class RuleController {

    private final RuleService ruleService;

    public RuleController(RuleService ruleService) {
        this.ruleService = ruleService;
    }

    @GetMapping
    public ResponseEntity<List<RuleDto>> list() {
        // COMPLETE: map ruleService.listRules() to RuleDto and return 200.
        // Until implemented, return an empty list (a safe default).
        //
        // COMPLETE (apprentice): retrieve registered rules and map each
        // persisted configuration to its response DTO. Original TODO retained.
        List<RuleDto> rules = ruleService.listRules()
                .stream()
                .map(RuleDto::from)
                .toList();

        return ResponseEntity.ok(rules);
    }

    @PutMapping("/{id}")
    public ResponseEntity<RuleDto> update(
            @PathVariable String id,
            @Valid @RequestBody RuleUpdateRequest request) {

        // SECURITY: id is bound by the framework as a path variable; the service must
        // reject any id that is not a registered rule, so a forged id cannot create state.
        // COMPLETE: delegate to ruleService.setEnabled(id, request.getEnabled()) and return
        // the updated rule as a RuleDto.
        return ResponseEntity.ok(
                RuleDto.from(ruleService.setEnabled(id, request.getEnabled()))
        );
    }
}
