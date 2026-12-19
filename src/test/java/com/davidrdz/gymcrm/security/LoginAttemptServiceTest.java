package com.davidrdz.gymcrm.security;

import com.davidrdz.gymcrm.exception.TooManyLoginAttemptsException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class LoginAttemptServiceTest {
    private static final String USER = "Jane.Doe";

    private MutableClock clock;
    private LoginAttemptService service;

    @BeforeEach
    void setUp() {
        clock = new MutableClock(Instant.parse("2026-12-19T10:00:00Z"));
        service = new LoginAttemptService(new LoginAttemptProperties(3, Duration.ofMinutes(5)), clock);
    }

    @Test
    void shouldAllowAttemptsBelowTheLimit() {
        failTimes(USER, 2);

        assertDoesNotThrow(() -> service.checkNotBlocked(USER));
    }

    @Test
    void shouldBlockAfterThirdFailureReportingFullBlockTime() {
        failTimes(USER, 3);

        TooManyLoginAttemptsException e = assertThrows(TooManyLoginAttemptsException.class,
                () -> service.checkNotBlocked(USER));
        assertEquals(300, e.getRetryAfterSeconds());
    }

    @Test
    void shouldReportRemainingBlockTime() {
        failTimes(USER, 3);
        clock.advance(Duration.ofMinutes(2));

        TooManyLoginAttemptsException e = assertThrows(TooManyLoginAttemptsException.class,
                () -> service.checkNotBlocked(USER));
        assertEquals(180, e.getRetryAfterSeconds());
    }

    @Test
    void shouldUnblockWhenBlockDurationElapses() {
        failTimes(USER, 3);
        clock.advance(Duration.ofMinutes(5));

        assertDoesNotThrow(() -> service.checkNotBlocked(USER));
    }

    @Test
    void shouldStartCountingFromZeroAfterTheBlockEnds() {
        failTimes(USER, 3);
        clock.advance(Duration.ofMinutes(5));

        failTimes(USER, 2);

        assertDoesNotThrow(() -> service.checkNotBlocked(USER));
    }

    @Test
    void shouldForgetOldFailuresThatNeverReachedTheLimit() {
        failTimes(USER, 2);
        clock.advance(Duration.ofMinutes(5));

        failTimes(USER, 1);

        assertDoesNotThrow(() -> service.checkNotBlocked(USER));
    }

    @Test
    void shouldResetCounterAfterSuccessfulLogin() {
        failTimes(USER, 2);
        service.recordSuccess(USER);

        failTimes(USER, 2);

        assertDoesNotThrow(() -> service.checkNotBlocked(USER));
    }

    @Test
    void shouldCountEachUserIndependently() {
        failTimes(USER, 3);

        assertDoesNotThrow(() -> service.checkNotBlocked("Bob.Stone"));
        assertThrows(TooManyLoginAttemptsException.class, () -> service.checkNotBlocked(USER));
    }

    @Test
    void shouldKeepUserBlockedWhenOtherEntriesAreCleanedUp() {
        failTimes(USER, 3);
        clock.advance(Duration.ofMinutes(1));

        failTimes("Other.User", 1);

        assertThrows(TooManyLoginAttemptsException.class, () -> service.checkNotBlocked(USER));
    }

    private void failTimes(String username, int times) {
        for (int i = 0; i < times; i++) {
            service.recordFailure(username);
        }
    }
}