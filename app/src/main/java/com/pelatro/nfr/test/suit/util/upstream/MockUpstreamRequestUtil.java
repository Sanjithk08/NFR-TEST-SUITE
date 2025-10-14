package com.pelatro.nfr.test.suit.util.upstream;

import com.pelatro.nfr.test.suit.config.UpstreamNFRConfiguration;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.nio.file.*;
import java.util.Objects;

/**
 * Mock implementation of UpstreamRequestUtil for testing purposes.
 * Simulates request/response behavior without actually executing scripts.
 */
public class MockUpstreamRequestUtil {

    private static final Logger logger = LogManager.getLogger(MockUpstreamRequestUtil.class);
    private static final String LAST_RESPONSE_FILE = "last_response.txt";

    private final UpstreamNFRConfiguration config;
    private final Path logsDirPath;
    private String lastResponse = "";
    private boolean endpointsAvailable = true;
    private boolean malformedResponse = false;
    private boolean oversizedResponse = false;

    public MockUpstreamRequestUtil(UpstreamNFRConfiguration config) {
        this.config = Objects.requireNonNull(config, "Configuration cannot be null");
        
        if (config.getLogsDir() == null) {
            throw new IllegalArgumentException("Configuration's logsDir cannot be null");
        }
        this.logsDirPath = Paths.get(config.getLogsDir());
        
        // Create logs directory if it doesn't exist
        try {
            Files.createDirectories(logsDirPath);
            Path responseFile = logsDirPath.resolve(LAST_RESPONSE_FILE);
            if (!Files.exists(responseFile)) {
                Files.createFile(responseFile);
            }
        } catch (IOException e) {
            logger.warn("Failed to create logs directory", e);
        }
    }

    public void sendValidRequest() {
        logger.info("Mock: Sending valid request");
        if (!endpointsAvailable) {
            lastResponse = "HTTP/1.1 503 Service Unavailable\nContent-Type: application/json\n\n{\"status\":\"error\",\"message\":\"503 Service Unavailable\"}";
        } else if (malformedResponse) {
            lastResponse = "HTTP/1.1 400 Bad Request\nContent-Type: application/json\n\n{\"status\":\"rejected\",\"message\":\"Request rejected due to malformed response from endpoint\"}";
        } else if (oversizedResponse) {
            lastResponse = "HTTP/1.1 413 Request Entity Too Large\nContent-Type: application/json\n\n{\"status\":\"rejected\",\"message\":\"Request rejected due to oversized response\"}";
        } else {
            lastResponse = "HTTP/1.1 200 OK\nContent-Type: application/json\n\n{\"status\":\"success\",\"message\":\"Request processed successfully\"}";
        }
        saveResponse();
    }

    public void sendInvalidRequest() {
        logger.info("Mock: Sending invalid/null request");
        lastResponse = "HTTP/1.1 400 Bad Request\nContent-Type: application/json\n\n{\"status\":\"error\",\"message\":\"Invalid request: null\"}";
        saveResponse();
    }

    public void sendHugePayload() {
        logger.info("Mock: Sending huge payload request");
        lastResponse = "HTTP/1.1 413 Payload Too Large\nContent-Type: application/json\n\n{\"status\":\"error\",\"message\":\"Payload size exceeds limit\"}";
        saveResponse();
    }

    private void saveResponse() {
        try {
            Path responseFile = logsDirPath.resolve(LAST_RESPONSE_FILE);
            Files.write(responseFile, lastResponse.getBytes(), StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e) {
            logger.warn("Failed to save response", e);
        }
    }

    public String getLastResponse() {
        try {
            Path responseFile = logsDirPath.resolve(LAST_RESPONSE_FILE);
            if (Files.exists(responseFile)) {
                return new String(Files.readAllBytes(responseFile));
            }
        } catch (IOException e) {
            logger.warn("Failed to read last response", e);
        }
        return lastResponse;
    }

    public void makeConfigInvalid() {
        logger.info("Mock: Making configuration invalid");
        // Simulate making config invalid
    }

    public void restoreConfigBackup() {
        logger.info("Mock: Restoring configuration backup");
        // Simulate restoring config backup
    }

    public void setEndpointsAvailable(boolean available) {
        this.endpointsAvailable = available;
        logger.info("Mock: Endpoints availability set to {}", available);
    }

    public void setMalformedResponse(boolean malformed) {
        this.malformedResponse = malformed;
        logger.info("Mock: Malformed response set to {}", malformed);
    }

    public void setOversizedResponse(boolean oversized) {
        this.oversizedResponse = oversized;
        logger.info("Mock: Oversized response set to {}", oversized);
    }
}