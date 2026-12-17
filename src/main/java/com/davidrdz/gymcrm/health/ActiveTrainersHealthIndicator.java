package com.davidrdz.gymcrm.health;

import com.davidrdz.gymcrm.repository.TrainerRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ActiveTrainersHealthIndicator implements HealthIndicator {
    private TrainerRepository trainerRepository;

    @Autowired
    public void setTrainerRepository(TrainerRepository trainerRepository) {
        this.trainerRepository = trainerRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Health health() {
        long activeCount = trainerRepository.countActive();
        if (activeCount == 0) {
            return Health.down()
                    .withDetail("reason", "No active trainers available")
                    .build();
        }
        return Health.up()
                .withDetail("activeTrainers", activeCount)
                .build();
    }
}