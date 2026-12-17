package com.harborft.tvs.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.harborft.tvs.domain.Decision;
import com.harborft.tvs.domain.ReasonCode;
import com.harborft.tvs.domain.ValidationResponse;
import com.harborft.tvs.persistence.AuditDecision;
import com.harborft.tvs.persistence.RuleConfig;
import com.harborft.tvs.service.RuleService;
import com.harborft.tvs.service.ValidationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest({ValidationController.class, RuleController.class})
@Import(ApiExceptionHandler.class)
class ApiControllerTest {

    private static final String TRANSACTION_ID =
            "123e4567-e89b-12d3-a456-426614174000";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ValidationService validationService;

    @MockBean
    private RuleService ruleService;

    @Test
    void validateReturnsAcceptedResponse() throws Exception {
        when(validationService.validate(any()))
                .thenReturn(ValidationResponse.accepted(TRANSACTION_ID));

        mockMvc.perform(post("/api/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validTransactionJson()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.decision").value("ACCEPTED"))
                .andExpect(jsonPath("$.transactionId").value(TRANSACTION_ID));

        verify(validationService).validate(any());
    }

    @Test
    void validateRejectsInvalidTransaction() throws Exception {
        String invalidJson = validTransactionJson()
                .replace("100.00", "-10.00");

        mockMvc.perform(post("/api/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.message").value("Request failed validation."));

        verifyNoInteractions(validationService);
    }

    @Test
    void validateRejectsMalformedJson() throws Exception {
        mockMvc.perform(post("/api/validate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{ invalid json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("MALFORMED_REQUEST"))
                .andExpect(jsonPath("$.message")
                        .value("Request body could not be parsed."));

        verifyNoInteractions(validationService);
    }

    @Test
    void decisionsReturnsAuditRecordsAsDtos() throws Exception {
        AuditDecision audit = new AuditDecision(
                TRANSACTION_ID,
                Decision.REJECTED,
                ReasonCode.AMOUNT_OVER_LIMIT,
                Instant.parse("2026-01-01T12:00:00Z")
        );

        when(validationService.getDecisions()).thenReturn(List.of(audit));

        mockMvc.perform(get("/api/decisions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].transactionId").value(TRANSACTION_ID))
                .andExpect(jsonPath("$[0].decision").value("REJECTED"))
                .andExpect(jsonPath("$[0].reasonCode")
                        .value("AMOUNT_OVER_LIMIT"))
                .andExpect(jsonPath("$[0].evaluatedAt")
                        .exists());
    }

    @Test
    void listRulesReturnsRuleDtos() throws Exception {
        when(ruleService.listRules()).thenReturn(List.of(
                new RuleConfig("AMOUNT_BOUNDS", "Amount bounds", true),
                new RuleConfig("CURRENCY_ALLOW_LIST", "Currency allow list", false)
        ));

        mockMvc.perform(get("/api/rules"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value("AMOUNT_BOUNDS"))
                .andExpect(jsonPath("$[0].name").value("Amount bounds"))
                .andExpect(jsonPath("$[0].enabled").value(true))
                .andExpect(jsonPath("$[1].enabled").value(false));
    }

    @Test
    void updateRuleReturnsUpdatedRule() throws Exception {
        RuleConfig updated = new RuleConfig(
                "AMOUNT_BOUNDS",
                "Amount bounds",
                false
        );

        when(ruleService.setEnabled("AMOUNT_BOUNDS", false))
                .thenReturn(updated);

        mockMvc.perform(put("/api/rules/AMOUNT_BOUNDS")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enabled\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("AMOUNT_BOUNDS"))
                .andExpect(jsonPath("$.enabled").value(false));

        verify(ruleService).setEnabled("AMOUNT_BOUNDS", false);
    }

    @Test
    void updateRuleRejectsUnknownRule() throws Exception {
        when(ruleService.setEnabled(eq("UNKNOWN_RULE"), anyBoolean()))
                .thenThrow(new NoSuchElementException("Unknown rule id"));

        mockMvc.perform(put("/api/rules/UNKNOWN_RULE")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enabled\":false}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("Resource not found."));
    }

    @Test
    void updateRuleRejectsMissingEnabledValue() throws Exception {
        mockMvc.perform(put("/api/rules/AMOUNT_BOUNDS")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("VALIDATION_FAILED"));

        verifyNoInteractions(ruleService);
    }

    private String validTransactionJson() {
        return """
                {
                  "transactionId": "%s",
                  "accountId": "acct-001",
                  "amount": 100.00,
                  "currency": "USD",
                  "merchantId": "merch-001",
                  "paymentMethod": "CARD",
                  "timestamp": "2026-01-01T12:00:00Z",
                  "reference": "invoice 12345"
                }
                """.formatted(TRANSACTION_ID);
    }
}
