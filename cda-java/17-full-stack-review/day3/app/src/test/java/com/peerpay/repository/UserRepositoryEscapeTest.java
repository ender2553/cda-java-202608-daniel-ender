package com.peerpay.repository;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class UserRepositoryEscapeTest {

    @Test
    void percentUnderscoreAndBackslashAreEscaped() {
        assertThat(UserRepository.escapeLike("a%b_c")).isEqualTo("a\\%b\\_c");
        assertThat(UserRepository.escapeLike("\\")).isEqualTo("\\\\");
        assertThat(UserRepository.escapeLike("\\%")).isEqualTo("\\\\\\%"); // the escape character itself is escaped first
        assertThat(UserRepository.escapeLike("plain")).isEqualTo("plain");
        assertThat(UserRepository.escapeLike("")).isEmpty();
    }
}
