package com.davidrdz.gymcrm.service;

import com.davidrdz.gymcrm.entity.Trainee;
import com.davidrdz.gymcrm.entity.Trainer;
import com.davidrdz.gymcrm.entity.TrainingType;
import com.davidrdz.gymcrm.entity.User;
import com.davidrdz.gymcrm.exception.ConflictException;
import com.davidrdz.gymcrm.exception.InvalidCredentialsException;
import com.davidrdz.gymcrm.repository.TraineeRepository;
import com.davidrdz.gymcrm.repository.TrainerRepository;
import com.davidrdz.gymcrm.repository.TrainingTypeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TrainerServiceTest {
    private static final String USERNAME = "John.Smith";
    private static final String PASSWORD = "secret12345";

    @Mock private TraineeRepository traineeRepository;
    @Mock private TrainerRepository trainerRepository;
    @Mock private TrainingTypeRepository trainingTypeRepository;
    @Mock private AuthenticationService authenticationService;
    @Mock private UsernameGenerator usernameGenerator;
    @Mock private PasswordGenerator passwordGenerator;
    @Mock private UserStatusService userStatusService;

    private TrainerService service;

    @BeforeEach
    void setUp() {
        service = new TrainerService();
        service.setTraineeRepository(traineeRepository);
        service.setTrainerRepository(trainerRepository);
        service.setTrainingTypeRepository(trainingTypeRepository);
        service.setAuthenticationService(authenticationService);
        service.setUsernameGenerator(usernameGenerator);
        service.setPasswordGenerator(passwordGenerator);
        service.setUserStatusService(userStatusService);
    }

    // --- create ---

    @Test
    void shouldCreateTrainerWithGeneratedCredentials() {
        Trainer trainer = newTrainer("John", "Smith", "Fitness");
        TrainingType fitness = type("Fitness");
        when(trainingTypeRepository.findByName("Fitness")).thenReturn(Optional.of(fitness));
        when(usernameGenerator.generate("John", "Smith")).thenReturn(USERNAME);
        when(passwordGenerator.generate()).thenReturn("abcde12345");
        when(trainerRepository.save(trainer)).thenReturn(trainer);

        Trainer created = service.create(trainer);

        assertEquals(USERNAME, created.getUser().getUsername());
        assertEquals("abcde12345", created.getUser().getPassword());
        assertTrue(created.getUser().isActive());
        assertSame(fitness, created.getSpecialization());
    }

    @Test
    void shouldRejectUnknownSpecializationOnCreate() {
        when(trainingTypeRepository.findByName("Boxing")).thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class,
                () -> service.create(newTrainer("John", "Smith", "Boxing")));
        verifyNoInteractions(trainerRepository);
    }

    @Test
    void shouldRejectMissingSpecializationOnCreate() {
        Trainer trainer = newTrainer("John", "Smith", "Fitness");
        trainer.setSpecialization(null);

        assertThrows(IllegalArgumentException.class, () -> service.create(trainer));
        verifyNoInteractions(trainerRepository);
    }

    @Test
    void shouldRejectBlankLastNameOnCreate() {
        assertThrows(IllegalArgumentException.class,
                () -> service.create(newTrainer("John", " ", "Fitness")));
        verifyNoInteractions(trainerRepository);
    }

    @Test
    void shouldRejectTrainerWithIdOnCreate() {
        Trainer trainer = newTrainer("John", "Smith", "Fitness");
        trainer.setId(1L);

        assertThrows(IllegalArgumentException.class, () -> service.create(trainer));
        verifyNoInteractions(trainerRepository);
    }

    @Test
    void shouldRejectMissingUserOnCreate() {
        assertThrows(IllegalArgumentException.class, () -> service.create(new Trainer()));
        verifyNoInteractions(trainerRepository);
    }

    @Test
    void shouldRejectTrainerWhenTraineeWithSameNameExists() {
        when(traineeRepository.existsByFirstNameAndLastName("John", "Smith")).thenReturn(true);
        assertThrows(ConflictException.class,
                () -> service.create(newTrainer("John", "Smith", "Fitness")));
        verifyNoInteractions(trainingTypeRepository, usernameGenerator, passwordGenerator, trainerRepository);
    }

    // --- matchCredentials ---

    @Test
    void shouldReturnTrueWhenCredentialsMatch() {
        when(authenticationService.authenticateTrainer(USERNAME, PASSWORD))
                .thenReturn(existingTrainer());

        assertTrue(service.matchCredentials(USERNAME, PASSWORD));
    }

    @Test
    void shouldReturnFalseWhenCredentialsDoNotMatch() {
        when(authenticationService.authenticateTrainer(USERNAME, "wrong"))
                .thenThrow(new InvalidCredentialsException("Invalid username or password"));

        assertFalse(service.matchCredentials(USERNAME, "wrong"));
    }

    // --- findByUsername ---

    @Test
    void shouldReturnAuthenticatedTrainer() {
        Trainer trainer = existingTrainer();
        when(authenticationService.authenticateTrainer(USERNAME, PASSWORD)).thenReturn(trainer);

        assertSame(trainer, service.findByUsername(USERNAME, PASSWORD));
    }

    // --- changePassword ---

    @Test
    void shouldChangePassword() {
        Trainer trainer = existingTrainer();
        when(authenticationService.authenticateTrainer(USERNAME, PASSWORD)).thenReturn(trainer);

        service.changePassword(USERNAME, PASSWORD, "newPass123");

        assertEquals("newPass123", trainer.getUser().getPassword());
    }

    @Test
    void shouldRejectBlankNewPassword() {
        Trainer trainer = existingTrainer();
        when(authenticationService.authenticateTrainer(USERNAME, PASSWORD)).thenReturn(trainer);

        assertThrows(IllegalArgumentException.class,
                () -> service.changePassword(USERNAME, PASSWORD, ""));
        assertEquals(PASSWORD, trainer.getUser().getPassword());
    }

    // --- update ---

    @Test
    void shouldUpdateProfileButKeepSpecialization() {
        Trainer trainer = existingTrainer();
        TrainingType original = trainer.getSpecialization();
        when(authenticationService.authenticateTrainer(USERNAME, PASSWORD)).thenReturn(trainer);
        Trainer changes = newTrainer("Johnny", "Smithson", "Yoga");
        changes.getUser().setActive(false);

        Trainer updated = service.update(USERNAME, PASSWORD, changes);

        assertEquals("Johnny", updated.getUser().getFirstName());
        assertEquals("Smithson", updated.getUser().getLastName());
        assertFalse(updated.getUser().isActive());
        assertSame(original, updated.getSpecialization());
        verifyNoInteractions(trainingTypeRepository);
    }

    @Test
    void shouldRejectMissingUserOnUpdate() {
        Trainer trainer = existingTrainer();
        when(authenticationService.authenticateTrainer(USERNAME, PASSWORD)).thenReturn(trainer);
        assertThrows(IllegalArgumentException.class,
                () -> service.update(USERNAME, PASSWORD, new Trainer()));
        assertEquals("John", trainer.getUser().getFirstName());
    }

    // --- changeStatus ---

    @Test
    void shouldDelegateStatusChangeToUserStatusService() {
        Trainer trainer = existingTrainer();
        when(authenticationService.authenticateTrainer(USERNAME, PASSWORD)).thenReturn(trainer);
        service.changeStatus(USERNAME, PASSWORD, false);
        verify(userStatusService).changeStatus(trainer.getUser(), false);
    }

    @Test
    void shouldNotChangeStatusWhenAuthenticationFails() {
        when(authenticationService.authenticateTrainer(USERNAME, "wrong"))
                .thenThrow(new InvalidCredentialsException("Invalid username or password"));
        assertThrows(InvalidCredentialsException.class,
                () -> service.changeStatus(USERNAME, "wrong", false));
        verifyNoInteractions(userStatusService);
    }

    // --- findUnassignedTrainers ---

    @Test
    void shouldReturnTrainersNotAssignedToTrainee() {
        Trainer anna = newTrainer("Anna", "Lee", "Yoga");
        when(authenticationService.authenticateTrainee("Jane.Doe", PASSWORD)).thenReturn(new Trainee());
        when(trainerRepository.findActiveNotAssignedToTrainee("Jane.Doe")).thenReturn(List.of(anna));

        assertEquals(List.of(anna), service.findUnassignedTrainers("Jane.Doe", PASSWORD));
    }

    @Test
    void shouldNotQueryUnassignedTrainersWhenAuthenticationFails() {
        when(authenticationService.authenticateTrainee("Jane.Doe", "wrong"))
                .thenThrow(new InvalidCredentialsException("Invalid username or password"));

        assertThrows(InvalidCredentialsException.class,
                () -> service.findUnassignedTrainers("Jane.Doe", "wrong"));
        verifyNoInteractions(trainerRepository);
    }

    // --- helpers ---

    private Trainer newTrainer(String firstName, String lastName, String typeName) {
        User user = new User();
        user.setFirstName(firstName);
        user.setLastName(lastName);
        Trainer trainer = new Trainer();
        trainer.setUser(user);
        trainer.setSpecialization(type(typeName));
        return trainer;
    }

    private Trainer existingTrainer() {
        Trainer trainer = newTrainer("John", "Smith", "Fitness");
        trainer.setId(1L);
        trainer.getUser().setUsername(USERNAME);
        trainer.getUser().setPassword(PASSWORD);
        trainer.getUser().setActive(true);
        return trainer;
    }

    private TrainingType type(String name) {
        TrainingType type = new TrainingType();
        type.setTrainingTypeName(name);
        return type;
    }
}