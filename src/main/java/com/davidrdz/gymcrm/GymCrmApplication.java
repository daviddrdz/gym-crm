package com.davidrdz.gymcrm;

import com.davidrdz.gymcrm.config.AppConfig;
import com.davidrdz.gymcrm.facade.GymCrmFacade;
import com.davidrdz.gymcrm.model.Trainee;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

public class GymCrmApplication {
    private static final Logger log = LoggerFactory.getLogger(GymCrmApplication.class);

    public static void main(String[] args) {
        try (var context = new AnnotationConfigApplicationContext(AppConfig.class)) {
            log.info("GymCrmApplication started with {} beans", context.getBeanDefinitionCount());

            GymCrmFacade facade = context.getBean(GymCrmFacade.class);

            Trainee trainee = new Trainee();
            trainee.setFirstName("Jane");
            trainee.setLastName("Doe");
            Trainee created = facade.createTrainee(trainee);

            log.info("Trainee created: {}", created);
            log.info("Total of trainees: {}", facade.findAllTrainees().size());
        }
    }
}