package com.peerpay.dto;

import java.math.BigDecimal;

/** The caller's own balance. Serialized as a JSON string such as "0.00" (JacksonConfig, NFR-10). */
public record AccountResponse(BigDecimal balance) {
}
