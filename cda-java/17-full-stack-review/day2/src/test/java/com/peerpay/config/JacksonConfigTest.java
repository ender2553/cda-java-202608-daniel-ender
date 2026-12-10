package com.peerpay.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;

class JacksonConfigTest {

    private record Sample(long id, BigDecimal amount) {
    }

    private final ObjectMapper mapper = buildMapper();

    private static ObjectMapper buildMapper() {
        Jackson2ObjectMapperBuilder builder = Jackson2ObjectMapperBuilder.json();
        new JacksonConfig().moneyAsString().customize(builder);
        return builder.build();
    }

    @Test
    void moneyIsAJsonStringWithTwoDecimalsAndIdsStayNumbers() throws Exception {
        assertThat(mapper.writeValueAsString(new Sample(7, new BigDecimal("12.5"))))
                .isEqualTo("{\"id\":7,\"amount\":\"12.50\"}");
        assertThat(mapper.writeValueAsString(new Sample(7, new BigDecimal("0"))))
                .isEqualTo("{\"id\":7,\"amount\":\"0.00\"}");
    }

    @Test
    void largeAmountsStayInPlainNotation() throws Exception {
        assertThat(mapper.writeValueAsString(new Sample(1, new BigDecimal("1E+3"))))
                .contains("\"1000.00\"");
    }

    @Test
    void neverRoundsMoneySilently() {
        assertThatThrownBy(() -> mapper.writeValueAsString(new Sample(1, new BigDecimal("1.005"))))
                .isInstanceOf(JsonMappingException.class);
    }

    @Test
    void readsAStringAmountExactlyWithoutADouble() throws Exception {
        Sample sample = mapper.readValue("{\"id\":1,\"amount\":\"0.10\"}", Sample.class);

        assertThat(sample.amount()).isEqualByComparingTo("0.10");
    }
}
