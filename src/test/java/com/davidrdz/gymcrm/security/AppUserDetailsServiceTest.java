package com.davidrdz.gymcrm.security;

import com.davidrdz.gymcrm.entity.User;
import com.davidrdz.gymcrm.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppUserDetailsServiceTest {
    @Mock private UserRepository userRepository;

    private AppUserDetailsService service;

    @BeforeEach
    void setUp() {
        service = new AppUserDetailsService();
        service.setUserRepository(userRepository);
    }

    @Test
    void shouldLoadUserDetailsFromStoredUser() {
        User user = new User();
        user.setUsername("Jane.Doe");
        user.setPassword("$2a$10$hash");
        user.setActive(false);
        when(userRepository.findByUsername("Jane.Doe")).thenReturn(Optional.of(user));

        UserDetails details = service.loadUserByUsername("Jane.Doe");

        assertEquals("Jane.Doe", details.getUsername());
        assertEquals("$2a$10$hash", details.getPassword());
        assertTrue(details.getAuthorities().isEmpty());
        assertTrue(details.isEnabled(), "Inactive profiles can still log in");
    }

    @Test
    void shouldThrowWhenUserDoesNotExist() {
        when(userRepository.findByUsername("Ghost.User")).thenReturn(Optional.empty());

        assertThrows(UsernameNotFoundException.class, () -> service.loadUserByUsername("Ghost.User"));
    }
}