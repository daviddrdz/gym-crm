package com.davidrdz.gymcrm.service;

import com.davidrdz.gymcrm.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class UsernameGeneratorTest {
    @Mock
    private UserRepository userRepository;

    private UsernameGenerator generator;

    @BeforeEach
    void setUp() {
        generator = new UsernameGenerator();
        generator.setUserRepository(userRepository);
    }

    @Test
    void shouldUseFirstAndLastNameWhenFree() {
        assertEquals("John.Smith", generator.generate("John", "Smith"));
        verify(userRepository).existsByUsername("John.Smith");
    }

    @Test
    void shouldAddSerialWhenUsernameIsTaken() {
        when(userRepository.existsByUsername("John.Smith")).thenReturn(true);
        assertEquals("John.Smith1", generator.generate("John", "Smith"));
    }

    @Test
    void shouldIncrementSerialUntilUsernameIsFree() {
        when(userRepository.existsByUsername("John.Smith")).thenReturn(true);
        when(userRepository.existsByUsername("John.Smith1")).thenReturn(true);
        assertEquals("John.Smith2", generator.generate("John", "Smith"));
    }

    @Test
    void shouldStripSurroundingSpaces() {
        assertEquals("John.Smith", generator.generate("  John ", " Smith  "));
    }
}
