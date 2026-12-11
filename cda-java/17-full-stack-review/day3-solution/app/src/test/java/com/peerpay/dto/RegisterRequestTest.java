package com.peerpay.dto;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class RegisterRequestTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    private static RegisterRequest valid() {
        return new RegisterRequest("alice_01", "Ana-Marie", "O'Neil", "alice@example.test", "x".repeat(12));
    }

    private Set<String> fieldsWithErrors(RegisterRequest request) {
        return validator.validate(request).stream()
                .map(ConstraintViolation::getPropertyPath).map(Object::toString).collect(Collectors.toSet());
    }

    private Map<String, String> messages(RegisterRequest request) {
        return validator.validate(request).stream().collect(Collectors.toMap(
                v -> v.getPropertyPath().toString(), ConstraintViolation::getMessage, (a, b) -> a));
    }

    private static RegisterRequest withPassword(String password) {
        return new RegisterRequest("abc", "A", "B", "a@b.test", password);
    }

    private static RegisterRequest withEmail(String email) {
        return new RegisterRequest("abc", "A", "B", email, "x".repeat(12));
    }

    @Test
    void aValidRequestHasNoViolations() {
        assertThat(validator.validate(valid())).isEmpty();
    }

    @Test
    void handleMustBe3To20LettersDigitsOrUnderscore() {
        assertThat(fieldsWithErrors(new RegisterRequest("ab", "A", "B", "a@b.test", "x".repeat(12)))).containsExactly("handle");
        assertThat(fieldsWithErrors(new RegisterRequest("a".repeat(21), "A", "B", "a@b.test", "x".repeat(12)))).containsExactly("handle");
        assertThat(fieldsWithErrors(new RegisterRequest("bad handle", "A", "B", "a@b.test", "x".repeat(12)))).containsExactly("handle");
        assertThat(fieldsWithErrors(new RegisterRequest("a'; DROP--", "A", "B", "a@b.test", "x".repeat(12)))).containsExactly("handle");
        assertThat(fieldsWithErrors(new RegisterRequest("abc", "A", "B", "a@b.test", "x".repeat(12)))).isEmpty();
        assertThat(fieldsWithErrors(new RegisterRequest("a".repeat(20), "A", "B", "a@b.test", "x".repeat(12)))).isEmpty();
    }

    @Test
    void passwordNeedsAtLeast12Characters() {
        assertThat(messages(withPassword("x".repeat(11)))).containsEntry("password", "Use at least 12 characters.");
        assertThat(fieldsWithErrors(withPassword("x".repeat(12)))).isEmpty();
    }

    @Test
    void passwordMaximumIs72BytesNotCharacters() {
        assertThat(fieldsWithErrors(withPassword("x".repeat(72)))).isEmpty();
        assertThat(fieldsWithErrors(withPassword("x".repeat(73)))).containsExactly("password");
        assertThat(fieldsWithErrors(withPassword("é".repeat(36)))).isEmpty(); // 36 chars, 72 bytes
        assertThat(messages(withPassword("é".repeat(37)))).containsEntry("password",
                "Use at most 72 bytes. Accented or non-Latin characters take more than one byte.");
        String emoji = new String(Character.toChars(0x1F600)); // 4 bytes in UTF-8
        assertThat(fieldsWithErrors(withPassword(emoji.repeat(18)))).isEmpty();
        assertThat(fieldsWithErrors(withPassword(emoji.repeat(19)))).containsExactly("password");
    }

    @Test
    void namesRejectMarkupDigitsAndTheNulCharacter() {
        assertThat(fieldsWithErrors(new RegisterRequest("abc", "<img src=x onerror=alert(1)>", "B", "a@b.test", "x".repeat(12)))).containsExactly("firstName");
        assertThat(fieldsWithErrors(new RegisterRequest("abc", "A", "B2", "a@b.test", "x".repeat(12)))).containsExactly("lastName");
        assertThat(fieldsWithErrors(new RegisterRequest("abc", "Al\u0000ice", "B", "a@b.test", "x".repeat(12)))).containsExactly("firstName");
        assertThat(fieldsWithErrors(new RegisterRequest("abc", "", "B", "a@b.test", "x".repeat(12)))).containsExactly("firstName");
        assertThat(fieldsWithErrors(new RegisterRequest("abc", "A".repeat(51), "B", "a@b.test", "x".repeat(12)))).containsExactly("firstName");
    }

    @Test
    void namesAcceptUnicodeLettersHyphensAndApostrophes() {
        assertThat(fieldsWithErrors(new RegisterRequest("abc", "Zoë", "García-López", "a@b.test", "x".repeat(12)))).isEmpty();
        assertThat(fieldsWithErrors(new RegisterRequest("abc", "D’Arcy", "O'Neil", "a@b.test", "x".repeat(12)))).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "not-an-email", "a b@b.test", "\"a b\"@b.test", "a@b@c.test", "@b.test", "a@",
            "a\u0000@b.test", "a b@b.test", "a b@b.test", "a@b.test\n"})
    void emailShapeMirrorsTheDatabaseCheck(String email) {
        assertThat(fieldsWithErrors(withEmail(email))).containsExactly("email");
    }

    @Test
    void emailLengthIsCappedAt254() {
        assertThat(fieldsWithErrors(withEmail("a".repeat(250) + "@b.test"))).containsExactly("email");
        assertThat(fieldsWithErrors(withEmail("a@b"))).isEmpty();
        assertThat(fieldsWithErrors(withEmail("a+tag@sub.b.test"))).isEmpty();
    }

    @Test
    void emailGivesTheFriendlyMessage() {
        assertThat(messages(withEmail("a b@b.test"))).containsEntry("email", "Enter a valid email address.");
    }

    @Test
    void missingFieldsAreRejectedWithTheRequiredMessage() {
        RegisterRequest empty = new RegisterRequest(null, null, null, null, null);

        assertThat(fieldsWithErrors(empty)).containsExactlyInAnyOrder("handle", "firstName", "lastName", "email", "password");
        assertThat(messages(empty).values()).containsOnly("This field is required.");
    }

    @Test
    void toStringNeverShowsThePasswordAndMasksTheEmail() {
        String text = valid().toString();

        assertThat(text).doesNotContain("xxxxxxxxxxxx").contains("password=****")
                .doesNotContain("alice@").contains("email=a***@example.test");
    }

    @Test
    void toStringMasksOddEmailsWithoutFailing() {
        assertThat(new RegisterRequest("abc", "A", "B", null, "x").toString()).contains("email=***");
        assertThat(new RegisterRequest("abc", "A", "B", "no-at-sign", "x").toString()).contains("email=***").doesNotContain("no-at");
        assertThat(new RegisterRequest("abc", "A", "B", "@x.test", "x").toString()).contains("email=***");
    }

    @Test
    void thereIsNoRoleComponentSoAClientCannotSetOne() {
        assertThat(RegisterRequest.class.getRecordComponents())
                .extracting(c -> c.getName())
                .containsExactly("handle", "firstName", "lastName", "email", "password");
    }
}
