package com.davidrdz.gymcrm.health;

import com.davidrdz.gymcrm.entity.TrainingType;
import com.davidrdz.gymcrm.repository.TrainingTypeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.Status;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrainingTypeCatalogHealthIndicatorTest {
    @Mock private TrainingTypeRepository trainingTypeRepository;

    private TrainingTypeCatalogHealthIndicator indicator;

    @BeforeEach
    void setUp() {
        indicator = new TrainingTypeCatalogHealthIndicator();
        indicator.setTrainingTypeRepository(trainingTypeRepository);
    }

    @Test
    void shouldReportUpWhenCatalogIsSeeded() {
        when(trainingTypeRepository.findAll()).thenReturn(List.of(new TrainingType()));

        Health health = indicator.health();

        assertEquals(Status.UP, health.getStatus());
        assertEquals(1, health.getDetails().get("count"));
    }

    @Test
    void shouldReportDownWhenCatalogIsEmpty() {
        when(trainingTypeRepository.findAll()).thenReturn(List.of());

        Health health = indicator.health();

        assertEquals(Status.DOWN, health.getStatus());
        assertEquals("No training types seeded", health.getDetails().get("reason"));
    }
}