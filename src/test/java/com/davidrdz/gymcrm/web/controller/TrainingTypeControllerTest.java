package com.davidrdz.gymcrm.web.controller;

import com.davidrdz.gymcrm.entity.TrainingType;
import com.davidrdz.gymcrm.facade.GymCrmFacade;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
public class TrainingTypeControllerTest {
    @Mock private GymCrmFacade facade;

    private MockMvc mockMvc;

    @BeforeEach
    public void setup() {
        mockMvc = MockMvcBuilders.standaloneSetup(new TrainingTypeController(facade)).build();
    }

    @Test
    void shouldReturnAllTrainingTypesAsJson() throws Exception {
        when(facade.findAllTrainingTypes()).
                thenReturn(List.of(type(1L, "Fitness"), type(2L, "Yoga")));

        mockMvc.perform(get("/api/v1/training-types"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("Fitness"))
                .andExpect(jsonPath("$[1].name").value("Yoga"));
    }

    @Test
    void shouldReturnEmptyArrayWhenThereAreNoTrainingTypes() throws Exception {
        when(facade.findAllTrainingTypes()).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/training-types"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    private TrainingType type(Long id, String name) {
        TrainingType type = new TrainingType();
        type.setId(id);
        type.setTrainingTypeName(name);
        return type;
    }
}
