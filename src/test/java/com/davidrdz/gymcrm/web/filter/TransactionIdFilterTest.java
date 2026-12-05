package com.davidrdz.gymcrm.web.filter;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class TransactionIdFilterTest {
    private final TransactionIdFilter filter = new TransactionIdFilter();
    private final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/training-types");
    private final MockHttpServletResponse response = new MockHttpServletResponse();

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    @Test
    void shouldGenerateIdWhenHeaderIsMissing() throws Exception {
        AtomicReference<String> idDuringRequest = new AtomicReference<>();

        filter.doFilter(request, response, captureMdcInto(idDuringRequest));

        String header = response.getHeader(TransactionIdFilter.HEADER);
        assertNotNull(header);
        assertEquals(header, idDuringRequest.get());
        assertDoesNotThrow(() -> UUID.fromString(header));
    }

    @Test
    void shouldReuseValidIncomingId() throws Exception {
        request.addHeader(TransactionIdFilter.HEADER, "client-abc-123");
        AtomicReference<String> idDuringRequest = new AtomicReference<>();

        filter.doFilter(request, response, captureMdcInto(idDuringRequest));

        assertEquals("client-abc-123", idDuringRequest.get());
        assertEquals("client-abc-123", response.getHeader(TransactionIdFilter.HEADER));
    }

    @Test
    void shouldReplaceIncomingIdWithUnsafeCharacters() throws Exception {
        request.addHeader(TransactionIdFilter.HEADER, "abc\r\nINFO fake log line");

        filter.doFilter(request, response, (req, res) -> { });

        String header = response.getHeader(TransactionIdFilter.HEADER);
        assertDoesNotThrow(() -> UUID.fromString(header));
    }

    @Test
    void shouldClearMdcAfterRequest() throws Exception {
        filter.doFilter(request, response, (req, res) -> { });

        assertNull(MDC.get(TransactionIdFilter.MDC_KEY));
    }

    @Test
    void shouldClearMdcEvenWhenRequestFails() {
        FilterChain failingChain = (req, res) -> {
            throw new IllegalStateException("boom");
        };

        assertThrows(IllegalStateException.class, () -> filter.doFilter(request, response, failingChain));
        assertNull(MDC.get(TransactionIdFilter.MDC_KEY));
    }

    private FilterChain captureMdcInto(AtomicReference<String> holder) {
        return (req, res) -> holder.set(MDC.get(TransactionIdFilter.MDC_KEY));
    }
}