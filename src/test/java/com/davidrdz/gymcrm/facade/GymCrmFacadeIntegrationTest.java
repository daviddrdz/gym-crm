package com.davidrdz.gymcrm.facade;

import com.davidrdz.gymcrm.config.AppConfig;
import com.davidrdz.gymcrm.entity.Trainee;
import com.davidrdz.gymcrm.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import static org.junit.jupiter.api.Assertions.*;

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
    void shouldGenerateUniqueUsernamesForSameName() {
        Trainee first = facade.createTrainee(newTrainee("Jane", "Doe"));
        Trainee second = facade.createTrainee(newTrainee("Jane", "Doe"));

        assertEquals("Jane.Doe", first.getUser().getUsername());
        assertEquals("Jane.Doe1", second.getUser().getUsername());
        assertEquals(10, first.getUser().getPassword().length());
        assertTrue(first.getUser().isActive());
    }

    @Test
    void shouldRunTraineeProfileLifecycle() {
        Trainee created = facade.createTrainee(newTrainee("Mike", "Ross"));
        String username = created.getUser().getUsername();
        String password = created.getUser().getPassword();

        assertTrue(facade.matchTraineeCredentials(username, password));
        assertFalse(facade.matchTraineeCredentials(username, "wrong"));

        facade.changeTraineePassword(username, password, "newPass123");
        assertTrue(facade.matchTraineeCredentials(username, "newPass123"));
        assertFalse(facade.matchTraineeCredentials(username, password));

        assertFalse(facade.toggleTraineeActive(username, "newPass123"));
        assertTrue(facade.toggleTraineeActive(username, "newPass123"));

        Trainee changes = newTrainee("Michael", "Ross");
        changes.setAddress("Main St 1");
        facade.updateTrainee(username, "newPass123", changes);

        Trainee reloaded = facade.findTraineeByUsername(username, "newPass123");
        assertEquals("Michael", reloaded.getUser().getFirstName());
        assertEquals("Main St 1", reloaded.getAddress());
        assertEquals(username, reloaded.getUser().getUsername());

        facade.deleteTrainee(username, "newPass123");
        assertFalse(facade.matchTraineeCredentials(username, "newPass123"));
    }

    private Trainee newTrainee(String firstName, String lastName) {
        User user = new User();
        user.setFirstName(firstName);
        user.setLastName(lastName);
        Trainee trainee = new Trainee();
        trainee.setUser(user);
        return trainee;
    }
}