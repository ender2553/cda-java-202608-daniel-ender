package com.peerpay.dto;

import java.util.List;

/** One page of results, newest or oldest first as the query says. The server fixes the page size (Architecture 3.1). */
public record PageResponse<T>(List<T> items, int page, boolean hasNext) {
}
