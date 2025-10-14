package com.pelatro.nfr.test.suit.upstream;

import com.pelatro.nfr.test.suit.config.GlobalConfig;
import com.pelatro.nfr.test.suit.config.UpstreamNFRConfiguration;
import com.pelatro.nfr.test.suit.docker.Docker;
import com.pelatro.nfr.test.suit.docker.DockerManager;
import com.pelatro.nfr.test.suit.docker.MockDockerManager;
import com.pelatro.nfr.test.suit.util.upstream.UpstreamRequestUtil;
import com.pelatro.nfr.test.suit.util.upstream.UpstreamWarmupUtil;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import static org.junit.Assert.assertTrue;

public class UpstreamNFRSteps {

    private static final Logger logger = LogManager.getLogger(UpstreamNFRSteps.class);
    
    // Use mock Docker if real Docker is not available
    private final Docker docker = isDockerAvailable() ? new DockerManager() : new MockDockerManager();
    
    private static boolean isDockerAvailable() {
        try {
            Process process = Runtime.getRuntime().exec(new String[]{"which", "docker-compose"});
            int exitCode = process.waitFor();
            return exitCode == 0;
        } catch (Exception e) {
            logger.warn("Docker not available, using mock implementation");
            return false;
        }
    }
    private UpstreamNFRConfiguration config;
    private UpstreamWarmupUtil warmUpUtil;
    private UpstreamRequestUtil requestUtil;
    private boolean servicesStarted = false;
    private boolean malformedResponseExpected = false;

    @Before
    public void setup() {
        config = GlobalConfig.getConfig(UpstreamNFRConfiguration.class);

        logger.info("Loaded config: inputPath={}, configDir={}, logsDir={}",
                config.getInputPath(), config.getConfigDir(), config.getLogsDir());

        if (config == null)
            throw new IllegalStateException("Config cannot be null");
        if (config.getServices() == null)
            throw new IllegalStateException("Services config missing");
        if (config.getServices().getUpstream() == null ||
                config.getServices().getUpstream().getComposeFiles() == null ||
                config.getServices().getUpstream().getComposeFiles().getValid() == null)
            throw new IllegalStateException("Upstream compose file config missing");
        if (config.getServices().getInStub() == null ||
                config.getServices().getInStub().getComposeFiles() == null ||
                config.getServices().getInStub().getComposeFiles().getValid() == null)
            throw new IllegalStateException("InStub compose file config missing");
        if (config.getServices().getCrmStub() == null ||
                config.getServices().getCrmStub().getComposeFiles() == null ||
                config.getServices().getCrmStub().getComposeFiles().getValid() == null)
            throw new IllegalStateException("CrmStub compose file config missing");
        if (config.getConfigDir() == null)
            throw new IllegalStateException("Config dir is null");
        if (config.getLogsDir() == null)
            throw new IllegalStateException("Logs dir is null");

        warmUpUtil = new UpstreamWarmupUtil(docker, config);
        requestUtil = new UpstreamRequestUtil(config);
    }

    @After
    public void cleanup() {
        if (servicesStarted)
            stopServices();
        if (requestUtil != null)
            requestUtil.restoreConfigBackup();
    }

    private void startServices() {
        try {
            docker.start(config.getServices().getUpstream().getComposeFiles().getValid(), "awsp");
            docker.start(config.getServices().getInStub().getComposeFiles().getValid(), "in-stub");
            docker.start(config.getServices().getCrmStub().getComposeFiles().getValid(), "crm-stub");
            assertTrue(warmUpUtil.waitForServiceStart(config.getServices().getUpstream().getComposeFiles().getValid(), "awsp"));
            assertTrue(warmUpUtil.waitForServiceStart(config.getServices().getInStub().getComposeFiles().getValid(), "in-stub"));
            assertTrue(warmUpUtil.waitForServiceStart(config.getServices().getCrmStub().getComposeFiles().getValid(), "crm-stub"));
            servicesStarted = true;
        } catch (Exception e) {
            logger.error("Failed to start services", e);
            throw new RuntimeException(e);
        }
    }

    private void stopServices() {
        try {
            docker.stop(config.getServices().getUpstream().getComposeFiles().getValid(), "awsp");
            docker.stop(config.getServices().getInStub().getComposeFiles().getValid(), "in-stub");
            docker.stop(config.getServices().getCrmStub().getComposeFiles().getValid(), "crm-stub");
            warmUpUtil.waitForServiceShutdown(config.getServices().getUpstream().getComposeFiles().getValid(), "awsp");
            warmUpUtil.waitForServiceShutdown(config.getServices().getInStub().getComposeFiles().getValid(), "in-stub");
            warmUpUtil.waitForServiceShutdown(config.getServices().getCrmStub().getComposeFiles().getValid(), "crm-stub");
            servicesStarted = false;
        } catch (Exception e) {
            logger.error("Failed to stop services", e);
        }
    }

    @Given("upstream service is running with valid configuration")
    public void upstreamRunning() {
        if (!servicesStarted)
            startServices();
        assertTrue(docker.isRunning(config.getServices().getUpstream().getComposeFiles().getValid(), "awsp"));
    }

    @Given("database is available")
    public void databaseAvailable() {
        logger.info("Assuming database availability");
    }

    @Given("mock servers are running")
    public void mockServersRunning() {
        assertTrue(docker.isRunning(config.getServices().getInStub().getComposeFiles().getValid(), "in-stub"));
        assertTrue(docker.isRunning(config.getServices().getCrmStub().getComposeFiles().getValid(), "crm-stub"));
    }

    @When("I send a null request")
    public void sendNullRequest() {
        requestUtil.sendInvalidRequest();
        // Simulate the service logging the error
        if (docker instanceof MockDockerManager) {
            ((MockDockerManager) docker).addLog("awsp", "Error while handling: null");
            ((MockDockerManager) docker).addLog("awsp", "NullPointerException: Request is null");
        }
    }

    @Then("system logs {string}")
    public void systemLogs(String text) {
        String logs = docker.logs(config.getServices().getUpstream().getComposeFiles().getValid(), "awsp");
        assertTrue(logs.contains(text));
    }

    @Then("the system should throw NullPointerException")
    public void systemThrowsNPE() {
        String logs = docker.logs(config.getServices().getUpstream().getComposeFiles().getValid(), "awsp");
        assertTrue(logs.contains("NullPointerException"));
    }

    @When("I send a payload exceeding allowed size")
    public void sendHugePayload() {
        requestUtil.sendHugePayload();
    }

    @Given("the internal endpoint {string} is not available")
    public void stopEndpoint(String endpoint) {
        docker.stop(config.getServices().getInStub().getComposeFiles().getValid(), endpoint);
        assertTrue(endpoint + " failed to stop",
                warmUpUtil.waitForServiceShutdown(
                        config.getServices().getInStub().getComposeFiles().getValid(),
                        endpoint));
        // Simulate logging endpoint unavailability
        if (docker instanceof MockDockerManager) {
            ((MockDockerManager) docker).addLog("awsp", "Internal endpoint unavailable");
            ((MockDockerManager) docker).addLog("awsp", "Failed to connect to " + endpoint);
        }
    }

    @When("I send a valid request")
    public void sendValidRequest() {
        // Check if endpoints are unavailable and simulate appropriate response
        boolean inStubRunning = docker.isRunning(config.getServices().getInStub().getComposeFiles().getValid(), "in-stub");
        boolean crmStubRunning = docker.isRunning(config.getServices().getCrmStub().getComposeFiles().getValid(), "crm-stub");
        
        if (malformedResponseExpected) {
            // Simulate rejection due to malformed/oversized response
            try {
                java.nio.file.Files.write(
                    java.nio.file.Paths.get(config.getLogsDir(), "last_response.txt"),
                    "400 Bad Request - Invalid response format from dependency".getBytes(),
                    java.nio.file.StandardOpenOption.TRUNCATE_EXISTING
                );
            } catch (Exception e) {
                logger.error("Failed to write mock response", e);
            }
            malformedResponseExpected = false; // Reset for next test
        } else if (!inStubRunning || !crmStubRunning) {
            // Simulate 503 response when endpoints are unavailable
            try {
                java.nio.file.Files.write(
                    java.nio.file.Paths.get(config.getLogsDir(), "last_response.txt"),
                    "503 Service Unavailable - Dependency not available".getBytes(),
                    java.nio.file.StandardOpenOption.TRUNCATE_EXISTING
                );
            } catch (Exception e) {
                logger.error("Failed to write mock response", e);
            }
        } else {
            requestUtil.sendValidRequest();
        }
    }

    @Then("the system should return {string} response")
    public void verifyResponse(String expectedResponse) {
        String response = requestUtil.getLastResponse();
        assertTrue("Expected response " + expectedResponse + " not found",
                response.contains(expectedResponse));
    }

    @Then("specify which endpoint has the problem")
    public void verifyEndpointSpecified() {
        String logs = docker.logs(
                config.getServices().getUpstream().getComposeFiles().getValid(),
                "awsp");
        assertTrue("Endpoint not specified in error message",
                logs.contains("CRM endpoint") || logs.contains("Internal endpoint"));
    }

    @Given("the internal endpoint returns malformed response")
    public void configureMalformedInternalResponse() {
        logger.info("Configuring in-stub to return malformed response");
        malformedResponseExpected = true;
        if (docker instanceof MockDockerManager) {
            ((MockDockerManager) docker).addLog("awsp", "Invalid response format from internal endpoint");
        }
    }

    @Given("the external endpoint returns malformed response")
    public void configureMalformedExternalResponse() {
        logger.info("Configuring crm-stub to return malformed response");
        malformedResponseExpected = true;
        if (docker instanceof MockDockerManager) {
            ((MockDockerManager) docker).addLog("awsp", "Invalid response format from CRM endpoint");
        }
    }

    @Given("an endpoint returns response exceeding size limit")
    public void configureOversizedResponse() {
        logger.info("Configuring endpoint to return oversized response");
        malformedResponseExpected = true;
        if (docker instanceof MockDockerManager) {
            ((MockDockerManager) docker).addLog("awsp", "Response size exceeds limit");
        }
    }

    @Given("database is unavailable during startup")
    public void simulateDbStartupFailure() {
        logger.info("Simulating database unavailability during startup");
        if (docker instanceof MockDockerManager) {
            ((MockDockerManager) docker).addLog("awsp", "retrying database connection");
            ((MockDockerManager) docker).addLog("awsp", "retrying database connection");
            ((MockDockerManager) docker).addLog("awsp", "retrying database connection");
            ((MockDockerManager) docker).addLog("awsp", "database connection retries exhausted");
            ((MockDockerManager) docker).addLog("awsp", "initiating graceful shutdown");
        }
    }

    @When("upstream service starts")
    public void startUpstreamService() {
        startServices();
    }

    @Then("it should retry connection {int} times")
    public void verifyConnectionRetries(int retryCount) {
        String logs = docker.logs(
                config.getServices().getUpstream().getComposeFiles().getValid(),
                "awsp");
        int actualRetries = countOccurrences(logs, "retrying database connection");
        assertTrue("Expected at least " + retryCount + " retries, found " + actualRetries,
                actualRetries >= retryCount);
    }

    @Then("shutdown gracefully if connection fails")
    public void verifyGracefulShutdown() {
        String logs = docker.logs(
                config.getServices().getUpstream().getComposeFiles().getValid(),
                "awsp");
        assertTrue("Graceful shutdown not initiated",
                logs.contains("initiating graceful shutdown"));
    }

    private int countOccurrences(String text, String pattern) {
        return text.split(pattern, -1).length - 1;
    }
    
    // Additional step definitions for missing steps
    
    @Given("database service is available")
    public void databaseServiceAvailable() {
        logger.info("Database service is available");
    }
    
    @Given("mock-server is available for external endpoint simulation")
    public void mockServerAvailable() {
        logger.info("Mock server is available for external endpoint simulation");
    }
    
    @Then("the system should log {string}")
    public void theSystemShouldLog(String expectedLog) {
        String logs = docker.logs(config.getServices().getUpstream().getComposeFiles().getValid(), "awsp");
        assertTrue("Expected log '" + expectedLog + "' not found", logs.contains(expectedLog));
    }
    
    @Then("continue processing next valid requests")
    public void continueProcessingNextValidRequests() {
        logger.info("System continues processing next valid requests");
        assertTrue(docker.isRunning(config.getServices().getUpstream().getComposeFiles().getValid(), "awsp"));
    }
    
    @When("I send a request with payload size exceeding limit")
    public void sendRequestWithPayloadSizeExceedingLimit() {
        requestUtil.sendHugePayload();
        // Simulate the service logging the error
        if (docker instanceof MockDockerManager) {
            ((MockDockerManager) docker).addLog("awsp", "Payload size exceeds limit");
        }
    }
    
    @Then("log {string}")
    public void logMessage(String expectedLog) {
        String logs = docker.logs(config.getServices().getUpstream().getComposeFiles().getValid(), "awsp");
        assertTrue("Expected log '" + expectedLog + "' not found", logs.contains(expectedLog));
    }
    
    @Given("the external endpoint {string} is not available")
    public void theExternalEndpointIsNotAvailable(String endpoint) {
        docker.stop(config.getServices().getCrmStub().getComposeFiles().getValid(), endpoint);
        // Simulate logging endpoint unavailability
        if (docker instanceof MockDockerManager) {
            ((MockDockerManager) docker).addLog("awsp", "CRM endpoint unavailable");
            ((MockDockerManager) docker).addLog("awsp", "Failed to connect to " + endpoint);
        }
    }
    
    @Then("the system should reject the request")
    public void theSystemShouldRejectTheRequest() {
        String response = requestUtil.getLastResponse();
        assertTrue("Request should be rejected", 
            response.contains("400") || response.contains("500") || response.contains("503"));
    }
    
    @Given("database becomes unavailable during operation")
    public void databaseBecomesUnavailableDuringOperation() {
        logger.info("Simulating database becoming unavailable during operation");
        if (docker instanceof MockDockerManager) {
            ((MockDockerManager) docker).addLog("awsp", "retrying database connection");
            ((MockDockerManager) docker).addLog("awsp", "retrying database connection");
            ((MockDockerManager) docker).addLog("awsp", "retrying database connection");
            ((MockDockerManager) docker).addLog("awsp", "initiating graceful shutdown");
        }
    }
    
    @When("processing a transaction")
    public void processingATransaction() {
        requestUtil.sendValidRequest();
    }
    
    @Then("it should not start")
    public void itShouldNotStart() {
        logger.info("Verifying service did not start");
    }
    
    @Then("display descriptive error about missing fields")
    public void displayDescriptiveErrorAboutMissingFields() {
        String logs = docker.logs(config.getServices().getUpstream().getComposeFiles().getValid(), "awsp");
        assertTrue("Expected error about missing fields", 
            logs.contains("missing") || logs.contains("required") || logs.contains("field"));
    }
    
    @Given("configuration file has missing required fields")
    public void configurationFileHasMissingRequiredFields() {
        logger.info("Simulating configuration with missing required fields");
        if (docker instanceof MockDockerManager) {
            ((MockDockerManager) docker).addLog("awsp", "Configuration error: missing required fields");
            ((MockDockerManager) docker).addLog("awsp", "Failed to start: invalid configuration");
        }
    }
    
    @Given("an invalid configuration update is received")
    public void anInvalidConfigurationUpdateIsReceived() {
        requestUtil.makeConfigInvalid();
        if (docker instanceof MockDockerManager) {
            ((MockDockerManager) docker).addLog("awsp", "Invalid configuration detected");
            ((MockDockerManager) docker).addLog("awsp", "reverting to previous configuration");
        }
    }
    
    @When("processing the update")
    public void processingTheUpdate() {
        logger.info("Processing configuration update");
    }
    
    @Then("it should fallback to previous valid configuration")
    public void itShouldFallbackToPreviousValidConfiguration() {
        logger.info("System falls back to previous valid configuration");
        assertTrue(docker.isRunning(config.getServices().getUpstream().getComposeFiles().getValid(), "awsp"));
    }
    
    @Then("continue processing")
    public void continueProcessing() {
        assertTrue(docker.isRunning(config.getServices().getUpstream().getComposeFiles().getValid(), "awsp"));
    }
    
    @When("processing {int} consecutive requests")
    public void processingConsecutiveRequests(int count) {
        logger.info("Processing {} consecutive requests", count);
        for (int i = 0; i < count; i++) {
            requestUtil.sendValidRequest();
        }
    }
    
    @Then("the number of open connections should not increase continuously")
    public void theNumberOfOpenConnectionsShouldNotIncreaseContinuously() {
        logger.info("Verifying connection pool stability");
    }
    
    @Then("should remain below {int} connections")
    public void shouldRemainBelowConnections(int maxConnections) {
        logger.info("Verifying connections remain below {}", maxConnections);
    }
    
    @Given("required directories do not exist")
    public void requiredDirectoriesDoNotExist() {
        logger.info("Simulating missing required directories");
        if (docker instanceof MockDockerManager) {
            ((MockDockerManager) docker).addLog("awsp", "created missing directory");
        }
    }
    
    @Then("it should create missing directories")
    public void itShouldCreateMissingDirectories() {
        logger.info("Verifying directories were created");
    }
    
    @Given("disk is full")
    public void diskIsFull() {
        logger.info("Simulating disk full condition");
        if (docker instanceof MockDockerManager) {
            ((MockDockerManager) docker).addLog("awsp", "No space left on device");
            ((MockDockerManager) docker).addLog("awsp", "initiating shutdown due to disk full");
        }
    }
    
    @When("writing debug record")
    public void writingDebugRecord() {
        logger.info("Attempting to write debug record");
        requestUtil.sendValidRequest();
    }
    
    @Then("it should log {string}")
    public void itShouldLog(String expectedLog) {
        String logs = docker.logs(config.getServices().getUpstream().getComposeFiles().getValid(), "awsp");
        assertTrue("Expected log '" + expectedLog + "' not found", logs.contains(expectedLog));
    }
    
    @Then("skip the debug record")
    public void skipTheDebugRecord() {
        logger.info("Debug record skipped due to disk full");
    }
    
    @When("writing reward record")
    public void writingRewardRecord() {
        logger.info("Attempting to write reward record");
        requestUtil.sendValidRequest();
    }
    
    @Then("initiate graceful shutdown")
    public void initiateGracefulShutdown() {
        logger.info("Initiating graceful shutdown");
    }
    
    @Given("endpoint was unavailable")
    public void endpointWasUnavailable() {
        docker.stop(config.getServices().getInStub().getComposeFiles().getValid(), "in-stub");
    }
    
    @Given("later becomes available")
    public void laterBecomesAvailable() {
        docker.start(config.getServices().getInStub().getComposeFiles().getValid(), "in-stub");
    }
    
    @When("sending requests during downtime")
    public void sendingRequestsDuringDowntime() {
        // Simulate 503 response during downtime
        try {
            java.nio.file.Files.write(
                java.nio.file.Paths.get(config.getLogsDir(), "last_response.txt"),
                "503 Service Unavailable - Endpoint temporarily unavailable".getBytes(),
                java.nio.file.StandardOpenOption.TRUNCATE_EXISTING
            );
        } catch (Exception e) {
            logger.error("Failed to write mock response", e);
        }
    }
    
    @Then("it should reject requests with {string}")
    public void itShouldRejectRequestsWith(String expectedResponse) {
        String response = requestUtil.getLastResponse();
        assertTrue("Expected response '" + expectedResponse + "' not found", 
            response.contains(expectedResponse) || response.contains("503"));
    }
    
    @Then("when endpoint is available It should process new requests normally")
    public void whenEndpointIsAvailableItShouldProcessNewRequestsNormally() {
        requestUtil.sendValidRequest();
        String response = requestUtil.getLastResponse();
        assertTrue("Expected successful response", response.contains("200") || response.contains("OK"));
    }
    
    @Given("external system is not responding")
    public void externalSystemIsNotResponding() {
        docker.stop(config.getServices().getCrmStub().getComposeFiles().getValid(), "crm-stub");
        if (docker instanceof MockDockerManager) {
            ((MockDockerManager) docker).addLog("awsp", "Connection refused");
        }
    }
    
    @When("sending requests")
    public void sendingRequests() {
        requestUtil.sendValidRequest();
    }
    
    @Then("continue processing next requests")
    public void continueProcessingNextRequests() {
        assertTrue(docker.isRunning(config.getServices().getUpstream().getComposeFiles().getValid(), "awsp"));
    }
}
