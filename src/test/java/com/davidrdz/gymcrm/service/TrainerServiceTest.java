package com.davidrdz.gymcrm.service;

import com.davidrdz.gymcrm.entity.Trainee;
import com.davidrdz.gymcrm.entity.Trainer;
import com.davidrdz.gymcrm.entity.TrainingType;
import com.davidrdz.gymcrm.entity.User;
import com.davidrdz.gymcrm.exception.ConflictException;
import com.davidrdz.gymcrm.exception.ResourceNotFoundException;
import com.davidrdz.gymcrm.repository.TraineeRepository;
import com.davidrdz.gymcrm.repository.TrainerRepository;
import com.davidrdz.gymcrm.repository.TrainingTypeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TrainerServiceTest {
    private static final String USERNAME = "John.Smith";
    private static final String PASSWORD = "secret12345";
    private static final Long FITNESS_ID = 1L;

    @Mock private TraineeRepository traineeRepository;
    @Mock private TrainerRepository trainerRepository;
    @Mock private TrainingTypeRepository trainingTypeRepository;
    @Mock private UsernameGenerator usernameGenerator;
    @Mock private PasswordGenerator passwordGenerator;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private UserStatusService userStatusService;

    private TrainerService service;

    @BeforeEach
    void setUp() {
        service = new TrainerService();
        service.setTraineeRepository(traineeRepository);
        service.setTrainerRepository(trainerRepository);
        service.setTrainingTypeRepository(trainingTypeRepository);
        service.setUsernameGenerator(usernameGenerator);
        service.setPasswordGenerator(passwordGenerator);
        service.setPasswordEncoder(passwordEncoder);
        service.setUserStatusService(userStatusService);
    }

    // --- create ---

    @Test
    void shouldCreateTrainerWithGeneratedCredentials() {
        Trainer trainer = newTrainer("John", "Smith", FITNESS_ID);
        TrainingType fitness = type(FITNESS_ID, "Fitness");
        when(trainingTypeRepository.findById(FITNESS_ID)).thenReturn(Optional.of(fitness));
        when(usernameGenerator.generate("John", "Smith")).thenReturn(USERNAME);
        when(passwordGenerator.generate()).thenReturn("abcde12345");
        when(passwordEncoder.encode("abcde12345")).thenReturn("hashed");
        when(trainerRepository.save(trainer)).thenReturn(trainer);

        Registered<Trainer> registered = service.create(trainer);

        Trainer created = registered.profile();
        assertEquals(USERNAME, created.getUser().getUsername());
        assertEquals("hashed", created.getUser().getPassword());
        assertEquals("abcde12345", registered.rawPassword());
        assertTrue(created.getUser().isActive());
        assertSame(fitness, created.getSpecialization());
    }

    @Test
    void shouldRejectUnknownSpecializationOnCreate() {
        when(trainingTypeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> service.create(newTrainer("John", "Smith", 99L)));
        verifyNoInteractions(trainerRepository);
    }

    @Test
    void shouldRejectMissingSpecializationOnCreate() {
        Trainer trainer = newTrainer("John", "Smith", FITNESS_ID);
        trainer.setSpecialization(null);

        assertThrows(IllegalArgumentException.class, () -> service.create(trainer));
        verifyNoInteractions(trainerRepository);
    }

    @Test
    void shouldRejectBlankLastNameOnCreate() {
        assertThrows(IllegalArgumentException.class,
                () -> service.create(newTrainer("John", " ", FITNESS_ID)));
        verifyNoInteractions(trainerRepository);
    }

    @Test
    void shouldRejectTrainerWithIdOnCreate() {
        Trainer trainer = newTrainer("John", "Smith", FITNESS_ID);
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
                () -> service.create(newTrainer("John", "Smith", FITNESS_ID)));
        verifyNoInteractions(trainingTypeRepository, usernameGenerator, passwordGenerator, trainerRepository);
    }

    @Test
    void shouldRejectSpecializationWithoutIdOnCreate() {
        Trainer trainer = newTrainer("John", "Smith", null);

        assertThrows(IllegalArgumentException.class, () -> service.create(trainer));
        verifyNoInteractions(trainingTypeRepository, trainerRepository);
    }

    // --- findByUsername ---

    @Test
    void shouldReturnTrainer() {
        Trainer trainer = existingTrainer();
        when(trainerRepository.findByUsernameWithTrainees(USERNAME)).thenReturn(Optional.of(trainer));
        assertSame(trainer, service.findByUsername(USERNAME));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldRejectBlankUsername(String username) {
        assertThrows(IllegalArgumentException.class, () -> service.findByUsername(username));
        verifyNoInteractions(trainerRepository);
    }

    @Test
    void shouldThrowNotFoundWhenTrainerProfileDoesNotExist() {
        when(trainerRepository.findByUsernameWithTrainees("Ghost.Trainer")).thenReturn(Optional.empty());

        ResourceNotFoundException e = assertThrows(ResourceNotFoundException.class,
                () -> service.findByUsername("Ghost.Trainer"));
        assertEquals("Trainer not found: Ghost.Trainer", e.getMessage());
    }

    // --- update ---

    @Test
    void shouldUpdateProfileButKeepSpecialization() {
        Trainer trainer = existingTrainer();
        TrainingType original = trainer.getSpecialization();
        when(trainerRepository.findByUsernameWithTrainees(USERNAME)).thenReturn(Optional.of(trainer));
        Trainer changes = newTrainer("Johnny", "Smithson", 99L);
        changes.getUser().setActive(false);

        Trainer updated = service.update(USERNAME, changes);

        assertEquals("Johnny", updated.getUser().getFirstName());
        assertEquals("Smithson", updated.getUser().getLastName());
        assertFalse(updated.getUser().isActive());
        assertSame(original, updated.getSpecialization());
        verifyNoInteractions(trainingTypeRepository);
    }

    @Test
    void shouldRejectMissingUserOnUpdate() {
        assertThrows(IllegalArgumentException.class,
                () -> service.update(USERNAME, new Trainer()));
        verifyNoInteractions(trainerRepository);
    }

    // --- changeStatus ---

    @Test
    void shouldDelegateStatusChangeToUserStatusService() {
        Trainer trainer = existingTrainer();
        when(trainerRepository.findByUsername(USERNAME)).thenReturn(Optional.of(trainer));
        service.changeStatus(USERNAME, false);
        verify(userStatusService).changeStatus(trainer.getUser(), false);
    }

    @Test
    void shouldNotChangeStatusWhenTrainerDoesNotExist() {
        when(trainerRepository.findByUsername("Ghost.Trainer")).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,
                () -> service.changeStatus("Ghost.Trainer", false));
        verifyNoInteractions(userStatusService);
    }

    // --- findUnassignedTrainers ---

    @Test
    void shouldReturnTrainersNotAssignedToTrainee() {
        Trainer anna = newTrainer("Anna", "Lee", 99L);
        when(traineeRepository.findByUsername("Jane.Doe")).thenReturn(Optional.of(new Trainee()));
        when(trainerRepository.findActiveNotAssignedToTrainee("Jane.Doe")).thenReturn(List.of(anna));
        assertEquals(List.of(anna), service.findUnassignedTrainers("Jane.Doe"));
    }

    @Test
    void shouldNotQueryUnassignedTrainersWhenTraineeDoesNotExist() {
        when(traineeRepository.findByUsername("Ghost.Trainee")).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,
                () -> service.findUnassignedTrainers("Ghost.Trainee"));
        verifyNoInteractions(trainerRepository);
    }

    // --- helpers ---

    private Trainer newTrainer(String firstName, String lastName, Long specializationId) {
        User user = new User();
        user.setFirstName(firstName);
        user.setLastName(lastName);
        Trainer trainer = new Trainer();
        trainer.setUser(user);
        trainer.setSpecialization(type(specializationId, "Fitness"));
        return trainer;
    }

    private Trainer existingTrainer() {
        Trainer trainer = newTrainer("John", "Smith", FITNESS_ID);
        trainer.setId(1L);
        trainer.getUser().setUsername(USERNAME);
        trainer.getUser().setPassword(PASSWORD);
        trainer.getUser().setActive(true);
        return trainer;
    }

    private TrainingType type(Long id, String name) {
        TrainingType type = new TrainingType();
        type.setId(id);
        type.setTrainingTypeName(name);
        return type;
    }
}