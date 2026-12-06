package com.davidrdz.gymcrm.web.dto;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;

class ChangePasswordRequestTest {
    @Test
    void shouldNotExposePasswordsInToString() {
        String text = new ChangePasswordRequest("oldSecret", "newSecret").toString();

        assertFalse(text.contains("oldSecret"));
        assertFalse(text.contains("newSecret"));
    }
}
