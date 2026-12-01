package com.davidrdz.gymcrm.config;

import com.davidrdz.gymcrm.model.Trainee;
import com.davidrdz.gymcrm.model.Trainer;
import com.davidrdz.gymcrm.model.Training;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Configuration
public class StorageConfig {
    @Bean
    public Map<Long, Trainer> trainerStorage() {
        return new ConcurrentHashMap<Long, Trainer>();
    }

    @Bean
    public Map<Long, Trainee> traineeStorage() {
        return new ConcurrentHashMap<Long, Trainee>();
    }

    @Bean
    public Map<Long, Training> trainingStorage() {
        return new ConcurrentHashMap<Long, Training>();
    }
}
