package com.davidrdz.gymcrm.facade;

import com.davidrdz.gymcrm.config.AppConfig;
import com.davidrdz.gymcrm.model.Trainee;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringJUnitConfig(AppConfig.class)
@TestPropertySource(properties = {
        "storage.init.file=classpath:data/test-data.json",
        "db.url=jdbc:h2:mem:facade"
})
@DirtiesContext
class GymCrmFacadeIntegrationTest {
    @Autowired
    private GymCrmFacade facade;

    @Test
    void shouldCreateTraineeWithUniqueUsername() {
        Trainee trainee = new Trainee();
        trainee.setFirstName("Jane");
        trainee.setLastName("Doe");

        Trainee created = facade.createTrainee(trainee);

        assertEquals("Jane.Doe1", created.getUsername());
        assertEquals(10, created.getPassword().length());
        assertTrue(created.isActive());
        assertTrue(facade.findTrainee(created.getUserId()).isPresent());
    }
}
