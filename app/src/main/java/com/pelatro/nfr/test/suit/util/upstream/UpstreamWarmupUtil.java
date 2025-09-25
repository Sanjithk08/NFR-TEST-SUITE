package com.pelatro.nfr.test.suit.util.upstream;

import com.pelatro.nfr.test.suit.common.Constants;
import com.pelatro.nfr.test.suit.config.UpstreamNFRConfiguration;
import com.pelatro.nfr.test.suit.docker.Docker;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Objects;

public class UpstreamWarmupUtil {

    private static final Logger logger = LogManager.getLogger(UpstreamWarmupUtil.class);
    private static final int DEFAULT_MAX_ATTEMPTS = 3;
    private static final int DEFAULT_INTERVAL_SECONDS = 5;

    private final Docker docker;
    private final UpstreamNFRConfiguration config;

    public UpstreamWarmupUtil(Docker docker, UpstreamNFRConfiguration config) {
        this.docker = Objects.requireNonNull(docker, "Docker client cannot be null");
        this.config = Objects.requireNonNull(config, "Configuration cannot be null");
    }

    public boolean waitForServiceStart(String composeFile, String serviceName) {
        Constants.UpstreamServiceType type = Constants.UpstreamServiceType.detect(serviceName);
        return waitForLog(composeFile, serviceName, type.getStartLog());
    }

    public boolean waitForServiceShutdown(String composeFile, String serviceName) {
        Constants.UpstreamServiceType type = Constants.UpstreamServiceType.detect(serviceName);
        return waitForLog(composeFile, serviceName, type.getShutdownLog());
    }

    public boolean waitForLog(String composeFile, String serviceName, String keyword) {
        int maxAttempts = config.getWarmUp() != null ?
                config.getWarmUp().getCount() : DEFAULT_MAX_ATTEMPTS;
        int intervalSeconds = config.getWarmUp() != null ?
                config.getWarmUp().getPeriod() : DEFAULT_INTERVAL_SECONDS;

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            String logs = docker.logs(composeFile, serviceName);

            if (logs != null && logs.contains(keyword)) {
                logger.info(String.format("Found '%s' in logs of '%s' (attempt %d)",
                        keyword, serviceName, attempt));
                return true;
            }

            logger.debug(String.format("Waiting for '%s' in '%s' logs (attempt %d/%d)",
                    keyword, serviceName, attempt, maxAttempts));
            sleep(intervalSeconds);
        }

        logger.error(String.format("Timeout: '%s' not found in '%s' logs after %d attempts",
                keyword, serviceName, maxAttempts));
        return false;
    }

    private void sleep(int seconds) {
        try {
            Thread.sleep(seconds * 1000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            logger.warn("Sleep interrupted", e);
        }
    }
}