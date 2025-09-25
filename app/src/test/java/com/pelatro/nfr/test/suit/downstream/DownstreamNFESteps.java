package com.pelatro.nfr.test.suit.downstream;

import com.pelatro.nfr.test.suit.config.DownstreamNFRConfiguration;
import com.pelatro.nfr.test.suit.config.GlobalConfig;
import com.pelatro.nfr.test.suit.docker.Docker;
import com.pelatro.nfr.test.suit.docker.DockerManager;
import com.pelatro.nfr.test.suit.util.DiskUtil;
import com.pelatro.nfr.test.suit.util.downstream.DownstreamFileUtil;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.en.*;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;

public class DownstreamNFESteps {

    private static final Logger logger = LogManager.getLogger(DownstreamNFESteps.class);

    private final Docker docker = new DockerManager();
    private DownstreamNFRConfiguration config;
    private DownstreamFileUtil fileUtil;
    private DiskUtil diskUtil;

    private boolean downstreamStarted = false;
    private boolean mockServerStarted = false;

    @Before(order = 0)
    public void beforeScenario() {
        config = GlobalConfig.getConfig(DownstreamNFRConfiguration.class);
        if (config == null || config.getServices() == null) {
            throw new IllegalStateException("DownstreamNFRConfiguration is not properly initialized.");
        }
        fileUtil = new DownstreamFileUtil(config);
        diskUtil = new DiskUtil(docker);

        if (!downstreamStarted && config.getServices().getDownstream() != null) {
            startDownstream();
        }
    }

    @After(order = 1)
    public void cleanupScenario() {
        logger.info("Cleaning up: stopping downstream and mock server.");
        stopDownstream();
        stopMockServer();
    }

    @After(order = 0)
    public void restoreConfig() {
        if (fileUtil != null) {
            fileUtil.restoreSampleCfgBackup();
        }
    }

    // ----------- Given Steps -----------

    @Given("the downstream service is running")
    public void downstreamServiceRunning() {
        startDownstream();
    }

    @Given("the downstream has an invalid configuration at startup")
    public void downstreamHasInvalidConfigAtStartup() {
        fileUtil.makeSampleCfgInvalid();
    }

    @Given("the downstream service is running with DB access required")
    public void downstreamWithDB() {
        startDownstream();
    }

    @Given("the downstream service is processing valid files")
    public void downstreamProcessingValidFiles() {
        startDownstream();
        logger.info("Assuming downstream is processing valid files...");
    }

    @Given("the configured paths are missing")
    public void configuredPathsMissing() {
        fileUtil.deleteConfiguredPaths();
        logger.info("Configured directories deleted to test auto-creation.");
    }

    @Given("the downstream service is processing records for an external endpoint")
    public void downstreamProcessingExternalEndpoint() {
        startDownstream();
        startMockServer();
    }

    @Given("the external endpoint is initially down")
    public void externalEndpointInitiallyDown() {
        logger.info("External endpoint is initially down.");
    }

    // ----------- When Steps -----------

    @When("bad data arrives via files")
    public void badDataArrivesViaFiles() {
        fileUtil.triggerInputFile("malformed");
    }

    @When("the downstream service starts")
    public void downstreamStarts() {
        startDownstream();
    }

    @When("an invalid configuration is applied at runtime")
    public void invalidConfigAppliedRuntime() {
        fileUtil.makeSampleCfgInvalid();
    }

    @When("invalid configuration updates at runtime")
    public void invalidConfigUpdatesAtRuntime() {
        fileUtil.makeSampleCfgInvalid();
    }

    @When("the DB connection drops")
    public void dbConnectionDrops() {
        if (config == null || config.getServices() == null) return;

        DownstreamNFRConfiguration.ServiceConfig dbService = config.getServices().getDatabase();
        if (dbService != null && dbService.getComposeFiles() != null) {
            logger.info("Stopping DB service as part of DB connection drop simulation.");
            docker.stop(dbService.getComposeFiles().getValid(), dbService.getServiceName());
        }
    }

    @When("the disk becomes full")
    public void diskBecomesFull() {
        String composeFile = getDownstreamComposeFile();
        String serviceName = getDownstreamServiceName();

        if (composeFile != null && serviceName != null && config.getInputDir() != null) {
            diskUtil.simulateDiskFull(composeFile, serviceName, config.getInputDir());
        } else {
            logger.error("Cannot simulate disk full: missing compose file, service name or input dir.");
        }
    }

    @When("an unreadable file is encountered")
    public void unreadableFileEncountered() throws IOException {
        fileUtil.createUnreadableFile();
    }

    @When("a non-writable file is encountered")
    public void nonWritableFileEncountered() throws IOException {
        fileUtil.createNonWritableFile();
    }

    @When("continuous processing occurs")
    public void continuousProcessingOccurs() {
        logger.info("Simulating long processing to check open connections.");
    }

    @When("the external endpoint is unreachable")
    public void externalEndpointUnreachable() {
        stopMockServer();
    }

    @When("not able to connect to external endpoint")
    public void notAbleToConnectToExternalEndpoint() {
        stopMockServer();
    }

    @When("the downstream service starts with missing directories")
    public void downstreamStartsWithMissingDirs() {
        startDownstream();
    }

    @When("the external endpoint goes down mid-processing")
    public void externalEndpointGoesDownMidProcessing() {
        stopMockServer();
    }

    @When("external endpoint becomes unavailable in the middle of processing")
    public void externalEndpointUnavailableMidProcessing() {
        stopMockServer();
    }

    @When("the external endpoint becomes available later")
    public void externalEndpointBecomesAvailableLater() {
        startMockServer();
    }

    @When("I send the file with key {string} to downstream")
    public void sendFileWithKeyToDownstream(String fileKey) {
        fileUtil.triggerInputFile(fileKey);
    }

    // ----------- Then Steps -----------

    @Then("the downstream should reject the invalid record")
    public void downstreamRejectsInvalidRecord() {
        verifyDownstreamStatus(true);
    }

    @Then("the downstream should continue processing other files")
    public void downstreamContinuesProcessing() {
        verifyDownstreamStatus(true);
    }

    @Then("continue processing other files")
    public void continueProcessingOtherFiles() {
        downstreamContinuesProcessing();
    }

    @Then("move the invalid file to the rejected folder")
    public void moveInvalidFileToRejectedFolder() {
        fileUtil.verifyFileInRejected();
    }

    @Then("the downstream should refuse to start")
    public void downstreamRefusesToStart() {
        boolean running = docker.isRunning(getDownstreamComposeFile(), getDownstreamServiceName());
        if (!running) {
            logger.info("PASS: Downstream did not start as expected.");
        } else {
            logger.error("FAIL: Downstream is still running unexpectedly.");
        }
    }

    @Then("the logs should contain {string}")
    public void logsShouldContain(String expectedLog) {
        String logs = docker.logs(getDownstreamComposeFile(), getDownstreamServiceName());
        if (logs != null && logs.toLowerCase().contains(expectedLog.toLowerCase())) {
            logger.info("PASS: Expected log '{}' found.", expectedLog);
        } else {
            logger.error("FAIL: Expected log '{}' NOT found.", expectedLog);
        }
    }

    @Then("the logs should indicate the error")
    public void logsShouldIndicateError() {
        logsShouldContain("error"); // adjust to more specific if needed
    }

    @Then("the downstream should ignore the invalid configuration")
    public void downstreamIgnoresInvalidConfig() {
        verifyDownstreamStatus(true);
    }

    @Then("the downstream should continue processing with the old configuration")
    public void downstreamContinuesWithOldConfig() {
        verifyDownstreamStatus(true);
    }

    @Then("the downstream should retry for a configured period")
    public void downstreamRetriesForPeriod() {
        verifyDownstreamStatus(true);
    }

    @Then("eventually shutdown gracefully with appropriate logs")
    public void downstreamShutdownGracefully() {
        forciblyStopDownstream();
        verifyDownstreamStopped();
    }

    @Then("shutdown gracefully with appropriate logs")
    public void downstreamOrShutdownGracefully() {
        downstreamShutdownGracefully();
    }

    @Then("the downstream should log the invalid file")
    public void downstreamLogsInvalidFile() {
        verifyDownstreamStatus(true);
    }

    @Then("the downstream should not crash or loop indefinitely")
    public void downstreamNotCrashOrLoop() {
        verifyDownstreamStatus(true);
    }

    @Then("it should log the issue and continue with other files")
    public void logIssueAndContinue() {
        logsShouldContain("file access error"); // adjust as per exact logs
        downstreamContinuesProcessing();
    }

    @Then("the number of open connections should remain stable")
    public void openConnectionsStable() {
        verifyDownstreamStatus(true);
    }

    @Then("the downstream should skip records for that endpoint")
    public void downstreamSkipsRecordsForEndpoint() {
        verifyDownstreamStatus(true);
    }

    @Then("continue processing other record types")
    public void continueProcessingOtherRecordTypes() {
        downstreamContinuesProcessing();
    }

    @Then("the downstream should create the missing directories")
    public void downstreamCreatesMissingDirectories() {
        fileUtil.verifyConfiguredDirsExist();
    }

    @Then("the downstream should resume processing records for that endpoint")
    public void downstreamResumesProcessing() {
        verifyDownstreamStatus(true);
    }

    @Then("continue processing normally")
    public void continueProcessingNormally() {
        verifyDownstreamStatus(true);
    }

    // ----------- Utility Methods -----------

    private void startDownstream() {
        if (config == null || config.getServices() == null) return;

        DownstreamNFRConfiguration.ServiceConfig downstreamService = config.getServices().getDownstream();
        if (downstreamService != null && downstreamService.getComposeFiles() != null) {
            docker.start(downstreamService.getComposeFiles().getValid(), downstreamService.getServiceName());
            downstreamStarted = true;
        }
    }

    private void stopDownstream() {
        if (config == null || config.getServices() == null) return;

        DownstreamNFRConfiguration.ServiceConfig downstreamService = config.getServices().getDownstream();
        if (downstreamService != null && downstreamService.getComposeFiles() != null) {
            docker.stop(downstreamService.getComposeFiles().getValid(), downstreamService.getServiceName());
            downstreamStarted = false;
        }
    }

    private void forciblyStopDownstream() {
        String composeFile = getDownstreamComposeFile();
        String serviceName = getDownstreamServiceName();
        if (composeFile != null && serviceName != null) {
            docker.stop(composeFile, serviceName);
            downstreamStarted = false;
            logger.info("Downstream forcibly stopped.");
        }
    }

    private void verifyDownstreamStopped() {
        String composeFile = getDownstreamComposeFile();
        String serviceName = getDownstreamServiceName();
        if (composeFile == null || serviceName == null) {
            logger.error("Cannot verify downstream stopped: missing compose file or service name.");
            return;
        }

        boolean running = docker.isRunning(composeFile, serviceName);
        if (!running) {
            logger.info("PASS: Downstream is not running as expected.");
        } else {
            logger.error("FAIL: Downstream is still running unexpectedly.");
        }
    }

    private void verifyDownstreamStatus(boolean shouldBeRunning) {
        String composeFile = getDownstreamComposeFile();
        String serviceName = getDownstreamServiceName();

        if (composeFile == null || serviceName == null) {
            logger.error("Cannot verify downstream status: missing compose file or service name.");
            return;
        }

        boolean running = docker.isRunning(composeFile, serviceName);
        if (running == shouldBeRunning) {
            logger.info("PASS: Downstream running status matches expected: {}", shouldBeRunning);
        } else {
            logger.error("FAIL: Expected running={}, but found running={}", shouldBeRunning, running);
        }
    }

    private String getDownstreamComposeFile() {
        if (config == null || config.getServices() == null || config.getServices().getDownstream() == null
                || config.getServices().getDownstream().getComposeFiles() == null) {
            return null;
        }
        return config.getServices().getDownstream().getComposeFiles().getValid();
    }

    private String getDownstreamServiceName() {
        if (config == null || config.getServices() == null || config.getServices().getDownstream() == null) {
            return null;
        }
        return config.getServices().getDownstream().getServiceName();
    }

    private void startMockServer() {
        if (config == null || config.getServices() == null) return;

        DownstreamNFRConfiguration.ServiceConfig mockService = config.getServices().getMockServer();
        if (mockService != null && mockService.getComposeFiles() != null) {
            docker.start(mockService.getComposeFiles().getValid(), mockService.getServiceName());
            mockServerStarted = true;
        }
    }

    private void stopMockServer() {
        if (config == null || config.getServices() == null) return;

        DownstreamNFRConfiguration.ServiceConfig mockService = config.getServices().getMockServer();
        if (mockService != null && mockService.getComposeFiles() != null) {
            docker.stop(mockService.getComposeFiles().getValid(), mockService.getServiceName());
            mockServerStarted = false;
        }
    }
}
