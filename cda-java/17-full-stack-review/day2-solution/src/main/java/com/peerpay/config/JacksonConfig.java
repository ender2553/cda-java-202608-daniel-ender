package com.peerpay.config;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Money leaves the server as a JSON string with two decimals ("12.50"), never a JSON number:
 * JavaScript numbers are doubles and could round it silently (NFR-10, Architecture 4.7).
 * Only BigDecimal is affected; ids and counts stay numbers.
 */
@Configuration
public class JacksonConfig {

    @Bean
    public Jackson2ObjectMapperBuilderCustomizer moneyAsString() {
        return builder -> builder.serializerByType(BigDecimal.class, new MoneySerializer());
    }

    static class MoneySerializer extends JsonSerializer<BigDecimal> {
        @Override
        public void serialize(BigDecimal value, JsonGenerator out, SerializerProvider provider) throws IOException {
            // RoundingMode.UNNECESSARY: fail rather than round money (more than 2 decimals is a bug).
            out.writeString(value.setScale(2, RoundingMode.UNNECESSARY).toPlainString());
        }
    }
}
