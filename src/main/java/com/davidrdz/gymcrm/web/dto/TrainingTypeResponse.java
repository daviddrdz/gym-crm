package com.davidrdz.gymcrm.web.dto;

import com.davidrdz.gymcrm.entity.TrainingType;

public record TrainingTypeResponse(Long id, String name) {
    public static TrainingTypeResponse from(TrainingType trainingType) {
        return new TrainingTypeResponse(trainingType.getId(), trainingType.getTrainingTypeName());
    }
}
