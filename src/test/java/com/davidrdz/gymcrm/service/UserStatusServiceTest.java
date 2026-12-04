package com.davidrdz.gymcrm.service;

import com.davidrdz.gymcrm.entity.User;
import com.davidrdz.gymcrm.exception.ConflictException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UserStatusServiceTest {
    private final UserStatusService service = new UserStatusService();

    @Test
    void changeStatusDeactivatesActiveUser() {
        User user = new User();
        user.setActive(true);

        service.changeStatus(user, false);

        assertFalse(user.isActive());
    }

    @Test
    void changeStatusToSameStateThrowsConflictAndKeepsState() {
        User user = new User();
        user.setActive(true);

        assertThrows(ConflictException.class, () -> service.changeStatus(user, true));
        assertTrue(user.isActive());
    }
}
