package com.davidrdz.gymcrm.health;

import com.davidrdz.gymcrm.entity.Trainer;
import com.davidrdz.gymcrm.entity.TrainingType;
import com.davidrdz.gymcrm.entity.User;
import com.davidrdz.gymcrm.facade.GymCrmFacade;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:health")
@DirtiesContext
class HealthEndpointIntegrationTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private GymCrmFacade facade;

    @Test
    void shouldExposeCustomHealthIndicatorsAsUpWhenSystemHasActiveTrainers() throws Exception {
        facade.createTrainer(newTrainer("Health", "Check"));

        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components.trainingTypeCatalog.status").value("UP"))
                .andExpect(jsonPath("$.components.activeTrainers.status").value("UP"));
    }

    private Trainer newTrainer(String firstName, String lastName) {
        User user = new User();
        user.setFirstName(firstName);
        user.setLastName(lastName);

        TrainingType type = new TrainingType();
        type.setId(typeId("Fitness"));

        Trainer trainer = new Trainer();
        trainer.setUser(user);
        trainer.setSpecialization(type);
        return trainer;
    }

    private Long typeId(String name) {
        return facade.findAllTrainingTypes().stream()
                .filter(t -> t.getTrainingTypeName().equals(name))
                .findFirst()
                .orElseThrow()
                .getId();
    }
}