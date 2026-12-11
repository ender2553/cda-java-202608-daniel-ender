package com.peerpay.domain;

/** Life of a money request. It changes state once: PENDING to one of the other three. */
public enum RequestStatus {
    PENDING,
    ACCEPTED,
    DECLINED,
    CANCELLED
}
