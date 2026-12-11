package com.peerpay.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.peerpay.config.JacksonConfig;
import com.peerpay.dto.TokenResponse;
import com.peerpay.error.ApiException;
import com.peerpay.service.AuthService;
import com.peerpay.service.RegistrationService;
import com.peerpay.testsupport.TestKeys;
import com.peerpay.testsupport.TestOpenSecurity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/** POST /api/auth/login at the controller level (the chain is a permit-all stand-in; SecurityWebMvcTest covers it). */
@WebMvcTest(value = AuthController.class, properties = "peerpay.db-password=unit-test-value")
@Import({JacksonConfig.class, TestOpenSecurity.class})
@ExtendWith(OutputCaptureExtension.class)
class LoginControllerTest {

    private static final String BODY = "{\"handle\":\"alice_01\",\"password\":\"correct-horse-battery\"}";

    @Autowired MockMvc mvc;
    @MockBean AuthService authService;
    @MockBean RegistrationService registrationService;

    @DynamicPropertySource
    static void jwtSecret(DynamicPropertyRegistry registry) {
        registry.add("peerpay.jwt.secret", TestKeys::secretBase64);
    }

    private MvcResult login(String body) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body)).andReturn();
    }

    @Test
    void aSuccessfulLoginReturnsTheTokenResponse() throws Exception {
        when(authService.login("alice_01", "correct-horse-battery")).thenReturn(new TokenResponse("a.b.c", "Bearer", 900));

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk())
                .andExpect(content().json("{\"accessToken\":\"a.b.c\",\"tokenType\":\"Bearer\",\"expiresIn\":900}", true));
    }

    @Test
    void everyFailureIsTheSame401ProblemWhateverTheServiceSays() throws Exception {
        when(authService.login(anyString(), anyString())).thenThrow(
                new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid credentials."));

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.detail").value("Invalid credentials."))
                .andExpect(jsonPath("$.correlationId").isNotEmpty());
    }

    @Test
    void blankFieldsAreA400WithNoServiceCall() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"handle\":\" \",\"password\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors.handle").value("This field is required."))
                .andExpect(jsonPath("$.errors.password").value("This field is required."));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(authService);
    }

    @Test
    void aPasswordOverSeventyTwoCharactersIsA400() throws Exception {
        MvcResult result = login("{\"handle\":\"alice_01\",\"password\":\"" + "p".repeat(73) + "\"}");

        assertThat(result.getResponse().getStatus()).isEqualTo(400);
        assertThat(result.getResponse().getContentAsString()).doesNotContain("ppppp");
        verifyNoInteractions(authService);
    }

    @Test
    void anyHandleShapeIsPassedToTheServiceSoTheServerNeverHintsWhatIsValid() throws Exception {
        when(authService.login(any(), any())).thenReturn(new TokenResponse("t", "Bearer", 900));

        login("{\"handle\":\"not a handle!\",\"password\":\"x\"}");

        verify(authService).login("not a handle!", "x");
    }

    @Test
    void extraFieldsAreIgnored() throws Exception {
        when(authService.login(any(), any())).thenReturn(new TokenResponse("t", "Bearer", 900));

        MvcResult result = login("{\"handle\":\"alice_01\",\"password\":\"x\",\"role\":\"ADMIN\",\"userId\":1}");

        assertThat(result.getResponse().getStatus()).isEqualTo(200);
        verify(authService).login("alice_01", "x");
    }

    @Test
    void aStubbedLoginAnswers501NotACrash() throws Exception {
        when(authService.login(any(), any())).thenThrow(new UnsupportedOperationException("TODO D2-L05"));

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isNotImplemented())
                .andExpect(jsonPath("$.code").value("NOT_IMPLEMENTED"));
    }

    @Test
    void neitherThePasswordNorTheTokenIsLogged(CapturedOutput output) throws Exception {
        when(authService.login(any(), any())).thenReturn(new TokenResponse("secret.token.value", "Bearer", 900));

        login("{\"handle\":\"alice_01\",\"password\":\"unmistakable-secret-77\"}");
        login("{\"handle\":\"alice_01\",\"password\":\"unmistakable-secret-77\",");

        assertThat(output.getAll()).doesNotContain("unmistakable-secret-77").doesNotContain("secret.token.value");
    }
}
