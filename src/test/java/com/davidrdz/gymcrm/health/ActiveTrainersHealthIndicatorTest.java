package com.davidrdz.gymcrm.health;

import com.davidrdz.gymcrm.repository.TrainerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.Status;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ActiveTrainersHealthIndicatorTest {
    @Mock private TrainerRepository trainerRepository;

    private ActiveTrainersHealthIndicator indicator;

    @BeforeEach
    void setUp() {
        indicator = new ActiveTrainersHealthIndicator();
        indicator.setTrainerRepository(trainerRepository);
    }

    @Test
    void shouldReportUpWhenThereAreActiveTrainers() {
        when(trainerRepository.countActive()).thenReturn(3L);

        Health health = indicator.health();

        assertEquals(Status.UP, health.getStatus());
        assertEquals(3L, health.getDetails().get("activeTrainers"));
    }

    @Test
    void shouldReportDownWhenThereAreNoActiveTrainers() {
        when(trainerRepository.countActive()).thenReturn(0L);

        Health health = indicator.health();

        assertEquals(Status.DOWN, health.getStatus());
        assertEquals("No active trainers available", health.getDetails().get("reason"));
    }
}