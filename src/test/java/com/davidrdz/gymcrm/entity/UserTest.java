package com.davidrdz.gymcrm.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UserTest {
    @Test
    void shouldJoinFirstAndLastName() {
        User user = new User();
        user.setFirstName("Jane");
        user.setLastName("Doe");

        assertEquals("Jane Doe", user.fullName());
    }
}
