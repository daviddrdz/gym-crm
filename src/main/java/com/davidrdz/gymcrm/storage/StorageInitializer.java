package com.davidrdz.gymcrm.storage;

import com.davidrdz.gymcrm.model.Trainee;
import com.davidrdz.gymcrm.model.Trainer;
import com.davidrdz.gymcrm.model.Training;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

@Component
public class StorageInitializer implements BeanPostProcessor {
    private static final Logger log = LoggerFactory.getLogger(StorageInitializer.class);

    private final JsonMapper jsonMapper = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();

    private Resource dataFile;
    private InitialData initialData;

    @Value("${storage.init.file}")
    public void setDataFile(Resource dataFile) {
        this.dataFile = dataFile;
    }

    @Override
    @SuppressWarnings("unchecked")
    public Object postProcessAfterInitialization(Object bean, String beanName) {
        switch (beanName) {
            case "trainerStorage" -> populate((Map<Long, Trainer>) bean,
                    getInitialData().trainers(), Trainer::getUserId, beanName);
            case "traineeStorage" -> populate((Map<Long, Trainee>) bean,
                    getInitialData().trainees(), Trainee::getUserId, beanName);
            case "trainingStorage" -> populate((Map<Long, Training>) bean,
                    getInitialData().trainings(), Training::getId, beanName);
            default -> { }
        }
        return bean;
    }

    private InitialData getInitialData() {
        if (initialData == null) {
            initialData = readInitialData();
        }
        return initialData;
    }

    private InitialData readInitialData() {
        try (InputStream input = dataFile.getInputStream()) {
            return jsonMapper.readValue(input, InitialData.class);
        } catch (IOException | JacksonException e) {
            throw new IllegalStateException("Couldn't load: " + dataFile.getDescription(), e);
        }
    }

    private <T> void populate(Map<Long, T> storage, List<T> items, Function<T,
            Long> idExtractor, String storageName) {
        for (T item : items) {
            Long id = idExtractor.apply(item);
            if (id == null) {
                throw new IllegalStateException("Couldn't find id for item: " + item);
            }
            if (storage.putIfAbsent(id, item) != null) {
                throw new IllegalStateException("ID " + id + " already exists in " + storageName);
            }
        }
        log.info("{}: {} records loaded", storageName, items.size());
    }
}
