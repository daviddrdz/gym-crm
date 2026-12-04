package com.davidrdz.gymcrm;

import com.davidrdz.gymcrm.config.AppConfig;
import com.davidrdz.gymcrm.entity.Trainee;
import com.davidrdz.gymcrm.entity.User;
import com.davidrdz.gymcrm.facade.GymCrmFacade;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

public class GymCrmApplication {
    private static final Logger log = LoggerFactory.getLogger(GymCrmApplication.class);

    public static void main(String[] args) {
        try (var context = new AnnotationConfigApplicationContext(AppConfig.class)) {
            log.info("GymCrmApplication started with {} beans", context.getBeanDefinitionCount());

            GymCrmFacade facade = context.getBean(GymCrmFacade.class);

            User user = new User();
            user.setFirstName("Jane");
            user.setLastName("Doe");
            Trainee trainee = new Trainee();
            trainee.setUser(user);

            Trainee created = facade.createTrainee(trainee);
            String username = created.getUser().getUsername();
            log.info("Trainee created with username {}", username);
            log.info("Credentials match: {}",
                    facade.matchTraineeCredentials(username, created.getUser().getPassword()));
        }
    }
}