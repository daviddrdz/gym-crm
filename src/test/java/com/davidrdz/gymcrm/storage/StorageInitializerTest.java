package com.davidrdz.gymcrm.storage;

import com.davidrdz.gymcrm.model.Trainer;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;

import java.util.HashMap;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class StorageInitializerTest {
    private final StorageInitializer initializer = new StorageInitializer();

    @Test
    void shouldFailWhenFileDoesNotExist() {
        initializer.setDataFile(new ClassPathResource("data/missing.json"));

        assertThrows(IllegalStateException.class, () ->
                initializer.postProcessAfterInitialization(
                        new HashMap<Long, Trainer>(), "trainerStorage"));
    }

    @Test
    void shouldFailWhenIdIsDuplicated() {
        String json = """
                {"trainers": [{"userId": 1}, {"userId": 1}]}
                """;
        initializer.setDataFile(new ByteArrayResource(json.getBytes()));
        assertThrows(IllegalStateException.class, () ->
                initializer.postProcessAfterInitialization(new HashMap<Long, Trainer>(), "trainerStorage"));
    }

    @Test
    void shouldIgnoreOtherBeans() {
        Object bean = new Object();
        assertSame(bean, initializer.postProcessAfterInitialization(bean, "otherBean"));
    }
}
