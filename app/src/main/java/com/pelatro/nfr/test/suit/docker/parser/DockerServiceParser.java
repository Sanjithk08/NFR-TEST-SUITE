package com.pelatro.nfr.test.suit.docker.parser;

import java.io.File;
import java.util.Map;

public interface DockerServiceParser<T> {

    String getServiceKey();

    void parseService(T config, File composeFile, Map<String, Object> yamlService);

    default void handleVolumes(T config, File composeFile, Map<String, Object> yamlService) {
    }
}
