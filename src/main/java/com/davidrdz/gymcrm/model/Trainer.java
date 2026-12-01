package com.davidrdz.gymcrm.model;

public class Trainer extends User {
    private Long userId;
    private TrainingType specialization;

    public void setUserId(Long userId) {
        this.userId = userId;
    }
    public Long getUserId() {
        return userId;
    }

    public TrainingType getSpecialization() {
        return specialization;
    }
    public void setSpecialization(TrainingType specialization) {
        this.specialization = specialization;
    }

    @Override
    public String toString() {
        return "Trainer{" +
                "userId=" + userId +
                ", username=" + getUsername() +
                ", active=" + isActive() +
                '}';
    }
}
