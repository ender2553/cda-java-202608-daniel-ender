package com.peerpay.error;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.servlet.FilterChain;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class CorrelationIdFilterTest {

    private final CorrelationIdFilter filter = new CorrelationIdFilter();

    @Test
    void setsHeaderAndMakesTheIdAvailableDuringTheRequest() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        List<UUID> seenInside = new ArrayList<>();
        FilterChain chain = (req, res) -> seenInside.add(CorrelationIdFilter.currentId());

        filter.doFilter(new MockHttpServletRequest(), response, chain);

        String header = response.getHeader(CorrelationIdFilter.HEADER);
        assertThat(header).isNotBlank();
        assertThat(seenInside).containsExactly(UUID.fromString(header));
    }

    @Test
    void clearsTheIdAfterTheRequestSoThreadsDoNotLeakIt() throws Exception {
        filter.doFilter(new MockHttpServletRequest(), new MockHttpServletResponse(), (req, res) -> { });

        assertThat(CorrelationIdFilter.currentId()).isNull();
    }

    @Test
    void ignoresAnIdSentByTheClient() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(CorrelationIdFilter.HEADER, "forged\nINFO fake log line");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> { });

        assertThat(response.getHeader(CorrelationIdFilter.HEADER)).doesNotContain("forged");
    }

    @Test
    void everyRequestGetsADifferentId() throws Exception {
        MockHttpServletResponse first = new MockHttpServletResponse();
        MockHttpServletResponse second = new MockHttpServletResponse();

        filter.doFilter(new MockHttpServletRequest(), first, (req, res) -> { });
        filter.doFilter(new MockHttpServletRequest(), second, (req, res) -> { });

        assertThat(first.getHeader(CorrelationIdFilter.HEADER)).isNotEqualTo(second.getHeader(CorrelationIdFilter.HEADER));
    }
}
