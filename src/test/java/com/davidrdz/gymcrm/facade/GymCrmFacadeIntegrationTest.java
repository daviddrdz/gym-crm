package com.davidrdz.gymcrm.facade;

import com.davidrdz.gymcrm.config.AppConfig;
import com.davidrdz.gymcrm.entity.*;
import com.davidrdz.gymcrm.exception.ConflictException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringJUnitConfig(AppConfig.class)
@TestPropertySource(properties = "db.url=jdbc:h2:mem:facade")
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

        facade.changeTraineeStatus(username, "newPass123", false);
        assertFalse(facade.findTraineeByUsername(username, "newPass123").getUser().isActive());
        assertThrows(ConflictException.class,
                () -> facade.changeTraineeStatus(username, "newPass123", false));
        facade.changeTraineeStatus(username, "newPass123", true);
        assertTrue(facade.findTraineeByUsername(username, "newPass123").getUser().isActive());

        Trainee changes = newTrainee("Michael", "Ross");
        changes.setAddress("Main St 1");
        changes.getUser().setActive(true);
        facade.updateTrainee(username, "newPass123", changes);

        Trainee reloaded = facade.findTraineeByUsername(username, "newPass123");
        assertEquals("Michael", reloaded.getUser().getFirstName());
        assertEquals("Main St 1", reloaded.getAddress());
        assertEquals(username, reloaded.getUser().getUsername());

        facade.deleteTrainee(username, "newPass123");
        assertFalse(facade.matchTraineeCredentials(username, "newPass123"));
    }

    @Test
    void shouldRunTrainerProfileLifecycle() {
        Trainer created = facade.createTrainer(newTrainer("Paul", "Walker", "Fitness"));
        String username = created.getUser().getUsername();
        String password = created.getUser().getPassword();

        assertEquals("Paul.Walker", username);
        assertEquals("Fitness", created.getSpecialization().getTrainingTypeName());
        assertTrue(facade.matchTrainerCredentials(username, password));

        facade.changeTrainerPassword(username, password, "newPass123");
        facade.changeTrainerStatus(username, "newPass123", false);

        Trainer changes = newTrainer("Paul", "Walker", "Yoga");
        changes.getUser().setActive(true);
        facade.updateTrainer(username, "newPass123", changes);

        Trainer reloaded = facade.findTrainerByUsername(username, "newPass123");
        assertEquals("Fitness", reloaded.getSpecialization().getTrainingTypeName());
        assertTrue(reloaded.getUser().isActive());
    }

    @Test
    void shouldListOnlyTrainersNotAssignedToTrainee() {
        Trainee trainee = facade.createTrainee(newTrainee("Rachel", "Zane"));
        String traineeUsername = trainee.getUser().getUsername();
        String traineePassword = trainee.getUser().getPassword();
        String assigned = facade.createTrainer(newTrainer("Harvey", "Specter", "Fitness"))
                .getUser().getUsername();
        String free = facade.createTrainer(newTrainer("Louis", "Litt", "Yoga"))
                .getUser().getUsername();

        Trainer inactiveTrainer = facade.createTrainer(newTrainer("Jessica", "Pearson", "Zumba"));
        String inactive = inactiveTrainer.getUser().getUsername();
        facade.changeTrainerStatus(inactive, inactiveTrainer.getUser().getPassword(), false);

        facade.updateTraineeTrainers(traineeUsername, traineePassword, List.of(assigned));

        List<String> unassigned = facade.findUnassignedTrainers(traineeUsername, traineePassword)
                .stream().map(t -> t.getUser().getUsername()).toList();
        assertTrue(unassigned.contains(free));
        assertFalse(unassigned.contains(assigned));
        assertFalse(unassigned.contains(inactive));
    }

    private Trainer newTrainer(String firstName, String lastName, String typeName) {
        User user = new User();
        user.setFirstName(firstName);
        user.setLastName(lastName);
        TrainingType type = new TrainingType();
        type.setTrainingTypeName(typeName);
        Trainer trainer = new Trainer();
        trainer.setUser(user);
        trainer.setSpecialization(type);
        return trainer;
    }

    private Trainee newTrainee(String firstName, String lastName) {
        User user = new User();
        user.setFirstName(firstName);
        user.setLastName(lastName);
        Trainee trainee = new Trainee();
        trainee.setUser(user);
        return trainee;
    }

    @Test
    void shouldAddAndQueryTrainingsAndCascadeOnTraineeDelete() {
        Trainee trainee = facade.createTrainee(newTrainee("Donna", "Paulsen"));
        String traineeUsername = trainee.getUser().getUsername();
        String traineePassword = trainee.getUser().getPassword();

        Trainer fitnessTrainer = facade.createTrainer(newTrainer("Katrina", "Bennett", "Fitness"));
        String fitnessUsername = fitnessTrainer.getUser().getUsername();
        String fitnessPassword = fitnessTrainer.getUser().getPassword();

        Trainer yogaTrainer = facade.createTrainer(newTrainer("Alex", "Williams", "Yoga"));
        String yogaUsername = yogaTrainer.getUser().getUsername();
        String yogaPassword = yogaTrainer.getUser().getPassword();

        facade.createTraining(traineeUsername, traineePassword, fitnessUsername,
                "Morning Run", LocalDate.of(2026, 1, 10), 60);
        facade.createTraining(traineeUsername, traineePassword, yogaUsername,
                "Evening Yoga", LocalDate.of(2026, 3, 5), 45);

        List<Training> fitness = facade.findTraineeTrainings(
                traineeUsername, traineePassword, null, null, null, "Fitness");
        assertEquals(1, fitness.size());
        Training training = fitness.get(0);
        assertEquals("Morning Run", training.getTrainingName());
        assertEquals(fitnessUsername, training.getTrainer().getUser().getUsername());
        assertEquals("Fitness", training.getTrainingType().getTrainingTypeName());

        List<String> forYogaTrainer = facade.findTrainerTrainings(
                        yogaUsername, yogaPassword, LocalDate.of(2026, 2, 1), null, "Donna")
                .stream().map(Training::getTrainingName).toList();
        assertEquals(List.of("Evening Yoga"), forYogaTrainer);

        facade.deleteTrainee(traineeUsername, traineePassword);
        assertTrue(facade.findTrainerTrainings(fitnessUsername, fitnessPassword, null, null, null).isEmpty());
        assertTrue(facade.findTrainerTrainings(yogaUsername, yogaPassword, null, null, null).isEmpty());
    }

    @Test
    void shouldNotRegisterSamePersonAsTrainerAndTrainee() {
        facade.createTrainer(newTrainer("Samantha", "Wheeler", "Fitness"));
        assertThrows(ConflictException.class,
                () -> facade.createTrainee(newTrainee("Samantha", "Wheeler")));
    }
}