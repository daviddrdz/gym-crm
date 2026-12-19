package com.davidrdz.gymcrm.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordEncoderConfigTest {
    private static final String PASSWORD = "secret12345";

    private final PasswordEncoder encoder = new PasswordEncoderConfig().passwordEncoder();

    @Test
    void shouldNotStorePasswordInPlainText() {
        String hash = encoder.encode(PASSWORD);

        assertNotEquals(PASSWORD, hash);
        assertTrue(encoder.matches(PASSWORD, hash));
        assertFalse(encoder.matches("wrong", hash));
    }

    @Test
    void shouldUseDifferentSaltForTheSamePassword() {
        assertNotEquals(encoder.encode(PASSWORD), encoder.encode(PASSWORD));
    }
}