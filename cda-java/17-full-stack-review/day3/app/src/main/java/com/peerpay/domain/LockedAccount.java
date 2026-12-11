package com.peerpay.domain;

import java.math.BigDecimal;

/**
 * An account row read WITH a row lock, joined to its owner's frozen flag. Because the flag comes from the
 * same statement that took the lock, it is the latest committed value (Architecture 4.2).
 */
public record LockedAccount(long id, long userId, BigDecimal balance, boolean frozen) {
}
