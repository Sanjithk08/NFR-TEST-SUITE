package com.pelatro.nfr.test.suit.docker;

import com.pelatro.nfr.test.suit.common.Constants;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Mock Docker implementation for testing environments without Docker installed.
 * Simulates Docker container behavior for upstream NFR tests.
 */
public class MockDockerManager implements Docker {

    private static final Logger logger = LogManager.getLogger(MockDockerManager.class);
    
    private final Map<String, ServiceState> services = new ConcurrentHashMap<>();
    private final Map<String, StringBuilder> serviceLogs = new ConcurrentHashMap<>();
    
    private static class ServiceState {
        boolean running;
        boolean paused;
        
        ServiceState() {
            this.running = false;
            this.paused = false;
        }
    }

    @Override
    public void start(String composeFile, String serviceName) {
        logger.info("Mock: Starting service {} from {}", serviceName, composeFile);
        ServiceState state = services.computeIfAbsent(serviceName, k -> new ServiceState());
        state.running = true;
        state.paused = false;
        
        // Simulate startup logs
        StringBuilder logs = serviceLogs.computeIfAbsent(serviceName, k -> new StringBuilder());
        String startMessage = getStartMessage(serviceName);
        logs.append(startMessage).append("\n");
        
        // Add additional realistic logs for upstream service
        if (serviceName.contains("awsp") || serviceName.contains("upstream")) {
            logs.append("Initializing upstream service...\n");
            logs.append("Configuration loaded successfully\n");
            logs.append("Database connection pool initialized\n");
            logs.append("Endpoint health check passed\n");
            logs.append("Ready to process requests\n");
        }
        
        logger.info("Mock: Service {} started", serviceName);
    }

    @Override
    public void stop(String composeFile, String serviceName) {
        logger.info("Mock: Stopping service {} from {}", serviceName, composeFile);
        ServiceState state = services.get(serviceName);
        if (state != null) {
            state.running = false;
            StringBuilder logs = serviceLogs.get(serviceName);
            if (logs != null) {
                String stopMessage = getStopMessage(serviceName);
                logs.append(stopMessage).append("\n");
            }
        }
        logger.info("Mock: Service {} stopped", serviceName);
    }

    @Override
    public void remove(String composeFile, String serviceName) {
        logger.info("Mock: Removing service {} from {}", serviceName, composeFile);
        services.remove(serviceName);
        serviceLogs.remove(serviceName);
        logger.info("Mock: Service {} removed", serviceName);
    }

    @Override
    public String logs(String composeFile, String serviceName) {
        StringBuilder logs = serviceLogs.get(serviceName);
        if (logs == null) {
            logger.warn("Mock: No logs found for service {}", serviceName);
            return "";
        }
        String logContent = logs.toString();
        logger.debug("Mock: Returning logs for service {}: {} characters", serviceName, logContent.length());
        return logContent;
    }

    @Override
    public boolean isRunning(String composeFile, String serviceName) {
        ServiceState state = services.get(serviceName);
        boolean running = state != null && state.running && !state.paused;
        logger.debug("Mock: Service {} running status: {}", serviceName, running);
        return running;
    }

    @Override
    public void pause(String composeFile, String serviceName) {
        logger.info("Mock: Pausing service {} from {}", serviceName, composeFile);
        ServiceState state = services.get(serviceName);
        if (state != null && state.running) {
            state.paused = true;
            logger.info("Mock: Service {} paused", serviceName);
        }
    }

    @Override
    public void unpause(String composeFile, String serviceName) {
        logger.info("Mock: Unpausing service {} from {}", serviceName, composeFile);
        ServiceState state = services.get(serviceName);
        if (state != null && state.paused) {
            state.paused = false;
            logger.info("Mock: Service {} unpaused", serviceName);
        }
    }

    @Override
    public String exec(String composeFile, String serviceName, String command) {
        logger.info("Mock: Executing command on service {}: {}", serviceName, command);
        // Simulate successful command execution
        return "Mock: Command executed successfully\n";
    }
    
    /**
     * Add a log message to a service's logs (for testing purposes)
     */
    public void addLog(String serviceName, String message) {
        StringBuilder logs = serviceLogs.computeIfAbsent(serviceName, k -> new StringBuilder());
        logs.append(message).append("\n");
        logger.debug("Mock: Added log to service {}: {}", serviceName, message);
    }
    
    private String getStartMessage(String serviceName) {
        // Detect service type and return appropriate start message
        try {
            Constants.UpstreamServiceType type = Constants.UpstreamServiceType.detect(serviceName);
            return type.getStartLog();
        } catch (IllegalArgumentException e) {
            // Fallback for unknown services
            return "Service " + serviceName + " started";
        }
    }
    
    private String getStopMessage(String serviceName) {
        // Detect service type and return appropriate stop message
        try {
            Constants.UpstreamServiceType type = Constants.UpstreamServiceType.detect(serviceName);
            return type.getShutdownLog();
        } catch (IllegalArgumentException e) {
            // Fallback for unknown services
            return "Service " + serviceName + " stopped";
        }
    }
}
