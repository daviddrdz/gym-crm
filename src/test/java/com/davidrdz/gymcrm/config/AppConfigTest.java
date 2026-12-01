package com.davidrdz.gymcrm.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringJUnitConfig(AppConfig.class)
public class AppConfigTest {
    @Value("${app.name}")
    private String appName;

    @Test
    void shouldLoadContextAndProperties() {
        assertEquals("Gym CRM", appName);
    }
}
