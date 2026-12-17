package com.davidrdz.gymcrm.config;

import com.davidrdz.gymcrm.repository.TrainerRepository;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MetricsConfig {

    @Bean
    public Gauge activeTrainersGauge(MeterRegistry registry, TrainerRepository trainerRepository) {
        return Gauge.builder("gymcrm.trainers.active", trainerRepository, TrainerRepository::countActive)
                .description("Number of currently active trainers")
                .register(registry);
    }
}