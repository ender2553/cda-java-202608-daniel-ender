package com.peerpay.validation;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Set;
import org.junit.jupiter.api.Test;

class MaxUtf8BytesValidatorTest {

    private record Holder(@MaxUtf8Bytes(value = 4, message = "too many bytes") String text) {
    }

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    private Set<ConstraintViolation<Holder>> check(String text) {
        return validator.validate(new Holder(text));
    }

    @Test
    void countsBytesNotCharacters() {
        assertThat(check("abcd")).isEmpty();            // 4 chars, 4 bytes
        assertThat(check("abcde")).hasSize(1);          // 5 bytes
        assertThat(check("éé")).isEmpty();    // 2 chars, 4 bytes
        assertThat(check("ééa")).hasSize(1);  // 3 chars, 5 bytes
    }

    @Test
    void anEmojiIsFourBytes() {
        String emoji = new String(Character.toChars(0x1F600));

        assertThat(check(emoji)).isEmpty();
        assertThat(check(emoji + "a")).hasSize(1);
    }

    @Test
    void nullIsValidBecauseNotNullReportsAMissingValue() {
        assertThat(check(null)).isEmpty();
    }

    @Test
    void usesTheMessageItWasGiven() {
        assertThat(check("abcde")).extracting(ConstraintViolation::getMessage).containsExactly("too many bytes");
    }

    @Test
    void theDefaultMessageIsSet() throws NoSuchMethodException {
        assertThat(MaxUtf8Bytes.class.getMethod("message").getDefaultValue()).isEqualTo("Too many bytes.");
    }
}
