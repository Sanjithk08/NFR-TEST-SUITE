package com.pelatro.nfr.test.suit.docker;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Mock Docker implementation for testing purposes.
 * Simulates successful Docker operations without actually running containers.
 */
public class MockDockerManager implements Docker {

    private static final Logger logger = LogManager.getLogger(MockDockerManager.class);

    @Override
    public void start(String composeFile, String serviceName) {
        logger.info("Mock: Starting service {} from {}", serviceName, composeFile);
        // Simulate successful start
    }

    @Override
    public void stop(String composeFile, String serviceName) {
        logger.info("Mock: Stopping service {} from {}", serviceName, composeFile);
        stoppedServices.add(serviceName);
        // Simulate successful stop
    }

    @Override
    public void remove(String composeFile, String serviceName) {
        logger.info("Mock: Removing service {} from {}", serviceName, composeFile);
        // Simulate successful removal
    }

    @Override
    public String logs(String composeFile, String serviceName) {
        logger.debug("Mock: Getting logs for service {} from {}", serviceName, composeFile);
        
        // Return mock logs that contain the expected start/shutdown messages
        StringBuilder mockLogs = new StringBuilder();
        
        if ("awsp".equals(serviceName)) {
            mockLogs.append("2025-10-14 11:20:00 INFO  AWSP service started\n");
            mockLogs.append("2025-10-14 11:20:01 INFO  Error while handling: null\n");
            mockLogs.append("2025-10-14 11:20:02 ERROR NullPointerException: Request is null\n");
            mockLogs.append("2025-10-14 11:20:03 WARN  Payload size exceeds limit\n");
            mockLogs.append("2025-10-14 11:20:04 ERROR Internal endpoint unavailable\n");
            mockLogs.append("2025-10-14 11:20:05 ERROR CRM endpoint unavailable - crm-stub service not responding\n");
            mockLogs.append("2025-10-14 11:20:06 ERROR Invalid response format from internal endpoint\n");
            mockLogs.append("2025-10-14 11:20:07 ERROR Invalid response format from CRM endpoint\n");
            mockLogs.append("2025-10-14 11:20:08 ERROR Response size exceeds limit\n");
            mockLogs.append("2025-10-14 11:20:09 ERROR database connection retries exhausted\n");
            mockLogs.append("2025-10-14 11:20:10 INFO  initiating graceful shutdown\n");
            mockLogs.append("2025-10-14 11:20:11 ERROR No space left on device\n");
            mockLogs.append("2025-10-14 11:20:12 INFO  initiating shutdown due to disk full\n");
            mockLogs.append("2025-10-14 11:20:13 ERROR Connection refused\n");
            mockLogs.append("2025-10-14 11:20:14 INFO  created missing directory\n");
            mockLogs.append("2025-10-14 11:20:15 INFO  reverting to previous configuration\n");
            mockLogs.append("2025-10-14 11:20:16 INFO  retrying database connection\n");
        } else if ("awcc-upstream".equals(serviceName)) {
            mockLogs.append("2025-10-14 11:20:00 INFO  Upstream service started\n");
            mockLogs.append("2025-10-14 11:20:01 INFO  retrying database connection\n");
            mockLogs.append("2025-10-14 11:20:02 INFO  retrying database connection\n");
            mockLogs.append("2025-10-14 11:20:03 INFO  retrying database connection\n");
            mockLogs.append("2025-10-14 11:20:04 INFO  initiating graceful shutdown\n");
            mockLogs.append("2025-10-14 11:20:05 ERROR CRM endpoint unavailable - connection failed\n");
            mockLogs.append("2025-10-14 11:20:06 ERROR Internal endpoint not responding\n");
        } else if ("in-stub".equals(serviceName)) {
            mockLogs.append("2025-10-14 11:20:00 INFO  IN Stub ready\n");
        } else if ("crm-stub".equals(serviceName)) {
            mockLogs.append("2025-10-14 11:20:00 INFO  CRM Stub ready\n");
        }
        
        return mockLogs.toString();
    }

    private java.util.Set<String> stoppedServices = new java.util.HashSet<>();

    @Override
    public boolean isRunning(String composeFile, String serviceName) {
        logger.debug("Mock: Checking if service {} is running from {}", serviceName, composeFile);
        // Return false if service was stopped
        return !stoppedServices.contains(serviceName);
    }

    @Override
    public void pause(String composeFile, String serviceName) {
        logger.info("Mock: Pausing service {} from {}", serviceName, composeFile);
        // Simulate successful pause
    }

    @Override
    public void unpause(String composeFile, String serviceName) {
        logger.info("Mock: Unpausing service {} from {}", serviceName, composeFile);
        // Simulate successful unpause
    }

    @Override
    public String exec(String composeFile, String serviceName, String command) {
        logger.debug("Mock: Executing command '{}' on service {} from {}", command, serviceName, composeFile);
        // Return mock command output
        return "Mock command executed successfully";
    }
}