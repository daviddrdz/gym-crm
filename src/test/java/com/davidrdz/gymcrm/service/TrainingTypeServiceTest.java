package com.davidrdz.gymcrm.service;

import com.davidrdz.gymcrm.entity.TrainingType;
import com.davidrdz.gymcrm.repository.TrainingTypeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class TrainingTypeServiceTest {
    @Mock private TrainingTypeRepository trainingTypeRepository;

    private TrainingTypeService service;

    @BeforeEach
    public void setup() {
        service = new TrainingTypeService();
        service.setTrainingTypeRepository(trainingTypeRepository);
    }

    @Test
    void shouldReturnAllTrainingTypes() {
        List<TrainingType> expected = List.of(new TrainingType());
        when(trainingTypeRepository.findAll()).thenReturn(expected);

        assertSame(expected, service.findAll());
    }
}
