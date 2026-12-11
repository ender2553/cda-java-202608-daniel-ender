package com.harborft.tvs;

import com.harborft.tvs.service.ValidationEngine;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class ApplicationContextTest {

    @Autowired
    private ValidationEngine engine;

    @Test
    void contextLoadsWithAllSixRulesWired() {
        assertThat(engine.getRules()).hasSize(6);
    }
}
