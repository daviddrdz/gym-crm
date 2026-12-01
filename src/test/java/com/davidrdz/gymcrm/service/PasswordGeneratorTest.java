package com.davidrdz.gymcrm.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordGeneratorTest {
    @Test
    void shouldGenerateTenAlphanumericCharacters() {
        String password = new PasswordGenerator().generate();
        assertTrue(password.matches("[A-Za-z0-9]{10}"));
    }
}
