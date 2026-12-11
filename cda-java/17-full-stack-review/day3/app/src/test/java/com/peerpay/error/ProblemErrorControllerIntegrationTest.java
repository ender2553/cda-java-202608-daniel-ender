package com.peerpay.error;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.peerpay.testsupport.TestKeys;
import jakarta.servlet.RequestDispatcher;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

/** /error answers in the one problem shape, not Spring Boot's default {timestamp, status, error, path} (Architecture 1.7). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
// Instructor / QA only: needs the separate peerpay_test database. Skipped (not failed) unless the
// Maven profile full-suite sets peerpay.fullSuite=true, so IntelliJ's "Run all tests" stays clean.
@EnabledIfSystemProperty(named = "peerpay.fullSuite", matches = "true")
class ProblemErrorControllerIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    @DynamicPropertySource
    static void jwtSecret(DynamicPropertyRegistry registry) {
        registry.add("peerpay.jwt.secret", TestKeys::secretBase64);
    }

    @Test
    void aDirectRequestGetsTheProblemShapeNotTheFrameworkDefault() throws Exception {
        MvcResult result = mvc.perform(get("/error")).andReturn();

        assertThat(result.getResponse().getContentType()).startsWith("application/problem+json");
        JsonNode body = mapper.readTree(result.getResponse().getContentAsString());
        assertThat(body.get("code").asText()).isEqualTo("NOT_FOUND");
        assertThat(body.get("status").asInt()).isEqualTo(404).isNotEqualTo(999);
        assertThat(body.has("timestamp")).isFalse();
        assertThat(body.has("path")).isFalse();
        assertThat(body.has("trace")).isFalse();
    }

    @Test
    void theStatusComesFromTheRequestAndTheExceptionTextIsNeverEchoed() throws Exception {
        MvcResult result = mvc.perform(get("/error")
                .requestAttr(RequestDispatcher.ERROR_STATUS_CODE, 500)
                .requestAttr(RequestDispatcher.ERROR_MESSAGE, "secret internal detail")
                .requestAttr(RequestDispatcher.ERROR_EXCEPTION, new IllegalStateException("secret internal detail"))).andReturn();

        assertThat(result.getResponse().getStatus()).isEqualTo(500);
        assertThat(result.getResponse().getContentAsString()).doesNotContain("secret").contains("\"code\":\"INTERNAL_ERROR\"")
                .contains("Something went wrong on our side.");
    }

    @Test
    void anOddStatusNumberFallsBackToNotFound() throws Exception {
        MvcResult result = mvc.perform(get("/error").requestAttr(RequestDispatcher.ERROR_STATUS_CODE, 999)).andReturn();

        assertThat(result.getResponse().getStatus()).isEqualTo(404);
    }
}
