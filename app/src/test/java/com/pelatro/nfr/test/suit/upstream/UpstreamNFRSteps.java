package com.pelatro.nfr.test.suit.upstream;

import com.pelatro.nfr.test.suit.config.GlobalConfig;
import com.pelatro.nfr.test.suit.config.UpstreamNFRConfiguration;
import com.pelatro.nfr.test.suit.docker.DockerManager;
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

    private final DockerManager docker = new DockerManager();
    private UpstreamNFRConfiguration config;
    private UpstreamWarmupUtil warmUpUtil;
    private UpstreamRequestUtil requestUtil;
    private boolean servicesStarted = false;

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
            docker.start(config.getServices().getUpstream().getComposeFiles().getValid(), "awcc-upstream");
            docker.start(config.getServices().getInStub().getComposeFiles().getValid(), "in-stub");
            docker.start(config.getServices().getCrmStub().getComposeFiles().getValid(), "crm-stub");
            assertTrue(warmUpUtil.waitForServiceStart(config.getServices().getUpstream().getComposeFiles().getValid(), "awcc-upstream"));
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
            docker.stop(config.getServices().getUpstream().getComposeFiles().getValid(), "awcc-upstream");
            docker.stop(config.getServices().getInStub().getComposeFiles().getValid(), "in-stub");
            docker.stop(config.getServices().getCrmStub().getComposeFiles().getValid(), "crm-stub");
            warmUpUtil.waitForServiceShutdown(config.getServices().getUpstream().getComposeFiles().getValid(), "awcc-upstream");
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
        assertTrue(docker.isRunning(config.getServices().getUpstream().getComposeFiles().getValid(), "awcc-upstream"));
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
    }

    @Then("system logs {string}")
    public void systemLogs(String text) {
        String logs = docker.logs(config.getServices().getUpstream().getComposeFiles().getValid(), "awsp");
        assertTrue(logs.contains(text));
    }

    @Then("system throws NullPointerException")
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
    }

    @When("I send a valid request")
    public void sendValidRequest() {
        requestUtil.sendValidRequest();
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
                config.getServices().getUpstream().getComposeFiles().getValid()
,
                "awcc-upstream");
        assertTrue("Endpoint not specified in error message",
                logs.contains("CRM endpoint") || logs.contains("Internal endpoint"));
    }

    @Given("the internal endpoint returns malformed response")
    public void configureMalformedInternalResponse() {
        logger.info("Configuring in-stub to return malformed response");
        // Add real implementation here if needed
    }

    @Given("the external endpoint returns malformed response")
    public void configureMalformedExternalResponse() {
        logger.info("Configuring crm-stub to return malformed response");
        // Add real implementation here if needed
    }

    @Given("an endpoint returns response exceeding size limit")
    public void configureOversizedResponse() {
        logger.info("Configuring endpoint to return oversized response");
        // Add real implementation here if needed
    }

    @Given("database is unavailable during startup")
    public void simulateDbStartupFailure() {
        logger.info("Simulating database unavailability during startup");
        // Add real simulation here
    }

    @When("upstream service starts")
    public void startUpstreamService() {
        startServices();
    }

    @Then("it should retry connection {int} times")
    public void verifyConnectionRetries(int retryCount) {
        String logs = docker.logs(
                config.getServices().getUpstream().getComposeFiles().getValid()
,
                "awcc-upstream");
        int actualRetries = countOccurrences(logs, "retrying database connection");
        assertTrue("Expected at least " + retryCount + " retries, found " + actualRetries,
                actualRetries >= retryCount);
    }

    @Then("shutdown gracefully if connection fails")
    public void verifyGracefulShutdown() {
        String logs = docker.logs(
                config.getServices().getUpstream().getComposeFiles().getValid()
,
                "awcc-upstream");
        assertTrue("Graceful shutdown not initiated",
                logs.contains("initiating graceful shutdown"));
    }

    private int countOccurrences(String text, String pattern) {
        return text.split(pattern, -1).length - 1;
    }
}
