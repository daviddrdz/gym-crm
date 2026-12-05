package com.davidrdz.gymcrm.web.controller;

import com.davidrdz.gymcrm.entity.TrainingType;
import com.davidrdz.gymcrm.facade.GymCrmFacade;
import com.davidrdz.gymcrm.web.dto.TrainingTypeResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("api/v1/training-types")
public class TrainingTypeController {
    private final GymCrmFacade facade;

    public TrainingTypeController(GymCrmFacade facade) {
        this.facade = facade;
    }

    @GetMapping
    public List<TrainingTypeResponse> getTrainingTypes() {
        return facade.findAllTrainingTypes().stream()
                .map(TrainingTypeResponse::from)
                .toList();
    }
}
