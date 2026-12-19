package com.davidrdz.gymcrm.config;

import com.davidrdz.gymcrm.entity.Trainer;
import com.davidrdz.gymcrm.entity.TrainingType;
import com.davidrdz.gymcrm.entity.User;
import com.davidrdz.gymcrm.facade.GymCrmFacade;
import io.micrometer.core.instrument.MeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestPropertySource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

@SpringBootTest
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:metrics")
@DirtiesContext
class MetricsConfigTest {
    @Autowired private MeterRegistry registry;
    @Autowired private GymCrmFacade facade;

    @Test
    void shouldCountNewActiveTrainerOutsideAnyTransaction() {
        double before = activeTrainers();

        facade.createTrainer(newTrainer("Gauge", "One"));

        assertEquals(before + 1, activeTrainers());
    }

    @Test
    void shouldNotCountDeactivatedTrainer() {
        Trainer created = facade.createTrainer(newTrainer("Gauge", "Two")).profile();
        double before = activeTrainers();

        facade.changeTrainerStatus(created.getUser().getUsername(), false);

        assertEquals(before - 1, activeTrainers());
    }

    private double activeTrainers() {
        double value = registry.get("gymcrm.trainers.active").gauge().value();
        assertFalse(Double.isNaN(value), "Gauge returned NaN: the query failed");
        return value;
    }

    private Trainer newTrainer(String firstName, String lastName) {
        User user = new User();
        user.setFirstName(firstName);
        user.setLastName(lastName);
        TrainingType type = new TrainingType();
        type.setId(facade.findAllTrainingTypes().get(0).getId());
        Trainer trainer = new Trainer();
        trainer.setUser(user);
        trainer.setSpecialization(type);
        return trainer;
    }
}