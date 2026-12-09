package com.peerpay.domain;

import java.math.BigDecimal;

/** One row of account. Money is BigDecimal, never double (NFR-10). */
public record Account(long id, long userId, BigDecimal balance) {
}
