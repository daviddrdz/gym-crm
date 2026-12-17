package com.davidrdz.gymcrm.health;

import com.davidrdz.gymcrm.repository.TrainingTypeRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class TrainingTypeCatalogHealthIndicator implements HealthIndicator {
    private TrainingTypeRepository trainingTypeRepository;

    @Autowired
    public void setTrainingTypeRepository(TrainingTypeRepository trainingTypeRepository) {
        this.trainingTypeRepository = trainingTypeRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Health health() {
        int count = trainingTypeRepository.findAll().size();
        if (count == 0) {
            return Health.down()
                    .withDetail("reason", "No training types seeded")
                    .build();
        }
        return Health.up()
                .withDetail("count", count)
                .build();
    }
}