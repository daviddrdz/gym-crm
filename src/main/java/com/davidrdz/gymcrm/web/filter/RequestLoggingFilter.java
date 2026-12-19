package com.davidrdz.gymcrm.web.filter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

public class RequestLoggingFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(RequestLoggingFilter.class);

    private static final int MAX_BODY_LENGTH = 1_000;
    private static final String MASK = "***";
    private static final Pattern SENSITIVE_JSON_FIELD = Pattern.compile(
            "(\"(?:password|oldPassword|newPassword|token)\"\\s*:\\s*)\"(?:[^\"\\\\]|\\\\.)*(?:\"|$)",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern SENSITIVE_QUERY_PARAM = Pattern.compile(
            "((?:password|oldPassword|newPassword)=)[^&]*",
            Pattern.CASE_INSENSITIVE);
    private static final String LOG_FORMAT = "REST {} {} | request: {} | response: {} {} ({} ms)";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        ContentCachingRequestWrapper cachedRequest = new ContentCachingRequestWrapper(request, MAX_BODY_LENGTH);
        ContentCachingResponseWrapper cachedResponse = new ContentCachingResponseWrapper(response);
        long start = System.currentTimeMillis();
        try {
            chain.doFilter(cachedRequest, cachedResponse);
        } finally {
            logCall(cachedRequest, cachedResponse, System.currentTimeMillis() - start);
            cachedResponse.copyBodyToResponse();
        }
    }

    private void logCall(ContentCachingRequestWrapper request, ContentCachingResponseWrapper response,
                         long durationMs) {
        int status = response.getStatus();
        Object[] args = {
                request.getMethod(),
                endpoint(request),
                body(request.getContentAsByteArray()),
                status,
                body(response.getContentAsByteArray()),
                durationMs
        };
        if (status >= 500) {
            log.error(LOG_FORMAT, args);
        } else if (status >= 400) {
            log.warn(LOG_FORMAT, args);
        } else {
            log.info(LOG_FORMAT, args);
        }
    }

    private String endpoint(HttpServletRequest request) {
        String query = request.getQueryString();
        if (query == null) {
            return request.getRequestURI();
        }
        return request.getRequestURI() + "?" + SENSITIVE_QUERY_PARAM.matcher(query).replaceAll("$1" + MASK);
    }

    private String body(byte[] content) {
        if (content.length == 0) {
            return "-";
        }
        String text = new String(content, StandardCharsets.UTF_8).replaceAll("[\\r\\n]+", " ");
        String masked = SENSITIVE_JSON_FIELD.matcher(text).replaceAll("$1\"" + MASK + "\"");
        return masked.length() > MAX_BODY_LENGTH ? masked.substring(0, MAX_BODY_LENGTH) + "...(truncated)" : masked;
    }
}
