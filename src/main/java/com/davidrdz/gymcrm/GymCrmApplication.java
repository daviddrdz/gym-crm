package com.davidrdz.gymcrm;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

public class GymCrmApplication {
    private static final Logger log = LoggerFactory.getLogger(GymCrmApplication.class);

    public static void main(String[] args) {
        try (var context = new AnnotationConfigApplicationContext(GymCrmApplication.class)) {
            log.info("GymCrmApplication started with {} beans", context.getBeanDefinitionCount());
        }
    }
}
