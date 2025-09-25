package com.pelatro.nfr.test.suit.util.adaptor;

import com.pelatro.nfr.test.suit.common.Constants;
import com.pelatro.nfr.test.suit.config.AdaptorNFRConfiguration;
import com.pelatro.nfr.test.suit.docker.Docker;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.Duration;

public class WarmUpUtil {

    private static final Logger logger = LogManager.getLogger(WarmUpUtil.class);

    private final Docker docker;
    private final AdaptorNFRConfiguration config;

    public WarmUpUtil(Docker docker, AdaptorNFRConfiguration config) {
        this.docker = docker;
        this.config = config;
    }

    public boolean waitForStart(String composeFile, String serviceName) {
        Constants.ServiceType type = Constants.ServiceType.detect(serviceName);
        return waitForLog(composeFile, serviceName, type.getStartLog());
    }

    public boolean waitForShutdown(String composeFile, String serviceName) {
        Constants.ServiceType type = Constants.ServiceType.detect(serviceName);

        if (type == Constants.ServiceType.CABINET) {
            int maxAttempts = config.getWarmUp().getCount();
            int intervalSeconds = config.getWarmUp().getPeriod();

            for (int attempt = 1; attempt <= maxAttempts; attempt++) {
                boolean running = docker.isRunning(composeFile, serviceName);
                if (!running) {
                    logger.info("Cabinet service '{}' stopped (detected via container state) on attempt {}",
                            serviceName, attempt);
                    return true;
                }

                logger.debug("Cabinet service '{}' still running, attempt {}/{}",
                        serviceName, attempt, maxAttempts);
                sleep(intervalSeconds);
            }

            logger.error("Timeout: Cabinet service '{}' did not stop within expected time", serviceName);
            return false;
        }

        return waitForLog(composeFile, serviceName, type.getShutdownLog());
    }

    public boolean waitForLog(String composeFile, String serviceName, String keyword) {
        int maxAttempts = config.getWarmUp().getCount();
        int intervalSeconds = config.getWarmUp().getPeriod();

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            String logs = docker.logs(composeFile, serviceName);

            if (logs != null && logs.toLowerCase().contains(keyword.toLowerCase())) {
                logger.info("Found '{}' in logs of '{}' (attempt {})", keyword, serviceName, attempt);
                return true;
            }

            logger.debug("Attempt {}/{}: Waiting for '{}' in '{}' logs...",
                    attempt, maxAttempts, keyword, serviceName);
            sleep(intervalSeconds);
        }

        logger.error("Timeout: '{}' not found in '{}' logs", keyword, serviceName);
        return false;
    }

    private void sleep(int seconds) {
        try {
            Thread.sleep(Duration.ofSeconds(seconds).toMillis());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
