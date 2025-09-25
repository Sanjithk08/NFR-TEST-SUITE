package com.pelatro.nfr.test.suit.config;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.File;
import java.io.IOException;

public class ConfigLoader {

    private final ObjectMapper mapper;

    public ConfigLoader() {
        this.mapper = new ObjectMapper()
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    public <T> T load(String path, Class<T> configClass) {
        try {
            return mapper.readValue(new File(path), configClass);
        } catch (IOException e) {
            throw new RuntimeException("Failed to load configuration from " + path, e);
        }
    }
}
