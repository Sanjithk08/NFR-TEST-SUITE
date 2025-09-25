package com.pelatro.nfr.test.suit.docker.parser;

import com.pelatro.nfr.test.suit.common.Constants;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.util.Map;

public abstract class BaseComposeParser<T> implements DockerServiceParser<T> {
    protected final Logger logger = LogManager.getLogger(getClass());

    @Override
    public void parseService(T config, File composeFile, Map<String, Object> yamlService) {
        if (yamlService == null) return;

        String containerName = (String) yamlService.get(Constants.Docker.ComposeKeys.CONTAINER_NAME);
        if (containerName != null) {
            logger.info("Detected {} container: {}", getServiceKey(), containerName);
        }

        handleVolumes(config, composeFile, yamlService);
    }

    protected String resolveHostPath(File composeFile, String hostPath) {
        return hostPath.startsWith("./")
                ? new File(composeFile.getParentFile(), hostPath.substring(2)).getAbsolutePath()
                : new File(hostPath).getAbsolutePath();
    }
}

