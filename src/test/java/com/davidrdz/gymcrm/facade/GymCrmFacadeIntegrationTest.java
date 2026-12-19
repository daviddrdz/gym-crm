package com.davidrdz.gymcrm.facade;

import com.davidrdz.gymcrm.entity.Trainee;
import com.davidrdz.gymcrm.entity.Trainer;
import com.davidrdz.gymcrm.entity.Training;
import com.davidrdz.gymcrm.entity.TrainingType;
import com.davidrdz.gymcrm.entity.User;
import com.davidrdz.gymcrm.exception.ConflictException;
import com.davidrdz.gymcrm.exception.InvalidCredentialsException;
import com.davidrdz.gymcrm.exception.ResourceNotFoundException;
import com.davidrdz.gymcrm.service.Registered;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestPropertySource;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:facade")
@DirtiesContext
class GymCrmFacadeIntegrationTest {
    @Autowired
    private GymCrmFacade facade;

    @Test
    void shouldGenerateUniqueUsernamesForSameName() {
        Registered<Trainee> first = facade.createTrainee(newTrainee("Jane", "Doe"));
        Registered<Trainee> second = facade.createTrainee(newTrainee("Jane", "Doe"));

        assertEquals("Jane.Doe", first.profile().getUser().getUsername());
        assertEquals("Jane.Doe1", second.profile().getUser().getUsername());
        assertEquals(10, first.rawPassword().length());
        assertTrue(first.profile().getUser().isActive());
    }

    @Test
    void shouldStorePasswordAsBCryptHash() {
        Registered<Trainee> registered = facade.createTrainee(newTrainee("Hash", "Check"));

        String stored = registered.profile().getUser().getPassword();
        assertNotEquals(registered.rawPassword(), stored);
        assertTrue(stored.startsWith("$2"));
    }

    @Test
    void shouldRunTraineeProfileLifecycle() {
        Registered<Trainee> created = facade.createTrainee(newTrainee("Mike", "Ross"));
        String username = created.profile().getUser().getUsername();
        String password = created.rawPassword();

        assertDoesNotThrow(() -> facade.login(username, password));
        assertThrows(InvalidCredentialsException.class, () -> facade.login(username, "wrong"));

        facade.changePassword(username, password, "newPass123");
        assertDoesNotThrow(() -> facade.login(username, "newPass123"));
        assertThrows(InvalidCredentialsException.class, () -> facade.login(username, password));

        facade.changeTraineeStatus(username, false);
        assertFalse(facade.findTraineeByUsername(username).getUser().isActive());
        assertThrows(ConflictException.class,
                () -> facade.changeTraineeStatus(username, false));
        facade.changeTraineeStatus(username, true);
        assertTrue(facade.findTraineeByUsername(username).getUser().isActive());

        Trainee changes = newTrainee("Michael", "Ross");
        changes.setAddress("Main St 1");
        changes.getUser().setActive(true);
        facade.updateTrainee(username, changes);

        Trainee reloaded = facade.findTraineeByUsername(username);
        assertEquals("Michael", reloaded.getUser().getFirstName());
        assertEquals("Main St 1", reloaded.getAddress());
        assertEquals(username, reloaded.getUser().getUsername());

        facade.deleteTrainee(username);
        assertThrows(ResourceNotFoundException.class, () -> facade.findTraineeByUsername(username));
    }

    @Test
    void shouldRunTrainerProfileLifecycle() {
        Registered<Trainer> created = facade.createTrainer(newTrainer("Paul", "Walker", "Fitness"));
        String username = created.profile().getUser().getUsername();
        String password = created.rawPassword();

        assertEquals("Paul.Walker", username);
        assertEquals("Fitness", created.profile().getSpecialization().getTrainingTypeName());
        assertDoesNotThrow(() -> facade.login(username, password));

        facade.changePassword(username, password, "newPass123");
        facade.changeTrainerStatus(username, false);

        Trainer changes = newTrainer("Paul", "Walker", "Yoga");
        changes.getUser().setActive(true);
        facade.updateTrainer(username, changes);

        Trainer reloaded = facade.findTrainerByUsername(username);
        assertEquals("Fitness", reloaded.getSpecialization().getTrainingTypeName());
        assertTrue(reloaded.getUser().isActive());
    }

    @Test
    void shouldListOnlyTrainersNotAssignedToTrainee() {
        String traineeUsername = facade.createTrainee(newTrainee("Rachel", "Zane"))
                .profile().getUser().getUsername();
        String assigned = facade.createTrainer(newTrainer("Harvey", "Specter", "Fitness"))
                .profile().getUser().getUsername();
        String free = facade.createTrainer(newTrainer("Louis", "Litt", "Yoga"))
                .profile().getUser().getUsername();

        String inactive = facade.createTrainer(newTrainer("Jessica", "Pearson", "Zumba"))
                .profile().getUser().getUsername();
        facade.changeTrainerStatus(inactive, false);

        facade.updateTraineeTrainers(traineeUsername, List.of(assigned));

        List<String> unassigned = facade.findUnassignedTrainers(traineeUsername)
                .stream().map(t -> t.getUser().getUsername()).toList();
        assertTrue(unassigned.contains(free));
        assertFalse(unassigned.contains(assigned));
        assertFalse(unassigned.contains(inactive));
    }

    @Test
    void shouldNotRegisterSamePersonAsTrainerAndTrainee() {
        facade.createTrainer(newTrainer("Samantha", "Wheeler", "Fitness"));
        assertThrows(ConflictException.class,
                () -> facade.createTrainee(newTrainee("Samantha", "Wheeler")));
    }

    @Test
    void shouldAddAndQueryTrainingsAndCascadeOnTraineeDelete() {
        String traineeUsername = facade.createTrainee(newTrainee("Donna", "Paulsen"))
                .profile().getUser().getUsername();
        String fitnessUsername = facade.createTrainer(newTrainer("Katrina", "Bennett", "Fitness"))
                .profile().getUser().getUsername();
        String yogaUsername = facade.createTrainer(newTrainer("Alex", "Williams", "Yoga"))
                .profile().getUser().getUsername();

        facade.createTraining(traineeUsername, fitnessUsername,
                "Morning Run", LocalDate.of(2026, 1, 10), 60);
        facade.createTraining(traineeUsername, yogaUsername,
                "Evening Yoga", LocalDate.of(2026, 3, 5), 45);

        List<Training> fitness = facade.findTraineeTrainings(
                traineeUsername, null, null, null, "Fitness");
        assertEquals(1, fitness.size());
        Training training = fitness.get(0);
        assertEquals("Morning Run", training.getTrainingName());
        assertEquals(fitnessUsername, training.getTrainer().getUser().getUsername());
        assertEquals("Fitness", training.getTrainingType().getTrainingTypeName());

        List<String> forYogaTrainer = facade.findTrainerTrainings(
                        yogaUsername, LocalDate.of(2026, 2, 1), null, "Donna")
                .stream().map(Training::getTrainingName).toList();
        assertEquals(List.of("Evening Yoga"), forYogaTrainer);

        facade.deleteTrainee(traineeUsername);
        assertTrue(facade.findTrainerTrainings(fitnessUsername, null, null, null).isEmpty());
        assertTrue(facade.findTrainerTrainings(yogaUsername, null, null, null).isEmpty());
    }

    private Trainer newTrainer(String firstName, String lastName, String typeName) {
        User user = new User();
        user.setFirstName(firstName);
        user.setLastName(lastName);
        TrainingType type = new TrainingType();
        type.setId(typeId(typeName));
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

    private Long typeId(String name) {
        return facade.findAllTrainingTypes().stream()
                .filter(type -> type.getTrainingTypeName().equals(name))
                .findFirst()
                .orElseThrow()
                .getId();
    }
}