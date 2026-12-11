package com.peerpay.service;

import com.peerpay.dto.TransactionView;

/** What a money action returns: the view, and whether it was a replay of an earlier request (HTTP 200 instead of 201). */
public record TransferOutcome(TransactionView view, boolean replay) {
}
