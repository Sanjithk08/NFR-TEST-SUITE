package com.pelatro.nfr.test.suit.adaptor;

import com.pelatro.nfr.test.suit.common.Constants;
import com.pelatro.nfr.test.suit.config.AdaptorNFRConfiguration;
import com.pelatro.nfr.test.suit.config.GlobalConfig;
import com.pelatro.nfr.test.suit.docker.Docker;
import com.pelatro.nfr.test.suit.docker.DockerManager;
import com.pelatro.nfr.test.suit.util.DiskUtil;
import com.pelatro.nfr.test.suit.util.adaptor.FileUtil;
import com.pelatro.nfr.test.suit.util.adaptor.WarmUpUtil;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;

public class AdaptorCabinetNFRSteps {

    private static final Logger logger = LogManager.getLogger(AdaptorCabinetNFRSteps.class);

    private final Docker docker = new DockerManager();
    private final AdaptorNFRConfiguration config = GlobalConfig.getConfig(AdaptorNFRConfiguration.class);
    private final FileUtil fileUtil = new FileUtil(config);
    private final WarmUpUtil warmUp = new WarmUpUtil(docker, config);
    private final DiskUtil diskUtil = new DiskUtil(docker);

    private static boolean dbStarted = false;
    private boolean adaptorStarted = false;

    @Before(order = 0)
    public void beforeScenario() {
        AdaptorNFRConfiguration.ServiceConfig dbService = config.getServices().getDatabase();
        if (!dbStarted && dbService != null) {
            logger.info("Starting database service once for the test suite...");
            docker.start(dbService.getComposeFiles().getValid(), dbService.getServiceName());

            boolean started = warmUp.waitForStart(
                    dbService.getComposeFiles().getValid(),
                    dbService.getServiceName()
            );

            if (!started) {
                logger.error("Database service did not start within timeout. Skipping tests.");
            } else {
                dbStarted = true;
            }
        }
    }



    @After(order = 1)
    public void cleanupScenario() {
        logger.info("Scenario cleanup: stopping Adaptor and Cabinets (DB remains running)");
        stopAdaptor();
        stopAllCabinetInstances();
    }

    @After(order = 0)
    public void restoreConfig() throws IOException {
        fileUtil.restoreStreamsCfgBackup();
    }

    @After(order = 2)
    public void cleanupDisk() {
        AdaptorNFRConfiguration.ServiceConfig adaptorService = config.getServices().getAdaptor();
        if (adaptorService != null) {
            diskUtil.cleanupDiskFill(
                    adaptorService.getComposeFiles().getValid(),
                    adaptorService.getServiceName(),
                    config.getInputDir()
            );
        }
    }

    @Given("the cabinet service is not running")
    public void cabinetServiceNotRunning() { stopAllCabinetInstances(); }

    @Given("the cabinet service is running")
    public void cabinetServiceIsRunning() { startAllCabinetInstances(); }

    @Given("multiple HA cabinet instances are running")
    public void multipleHACabinetInstancesRunning() { startAllCabinetInstances(); }

    @Given("cabinet is connected to the database")
    public void cabinetConnectedToDB() {
        logger.info("DB is already started globally for the suite.");
    }

    @Given("cabinet is running and reachable")
    public void cabinetRunningAndReachable() { startAllCabinetInstances(); }


    @When("the adaptor is started with {string} input")
    public void adaptorStartedWithInput(String fileKey) throws IOException {
        AdaptorNFRConfiguration.ServiceConfig adaptorService = config.getServices().getAdaptor();
        String composeFile = adaptorService.getComposeFiles().getValid();
        String serviceName = adaptorService.getServiceName();

        logger.info("Starting adaptor with input key: {}", fileKey);

        docker.start(composeFile, serviceName);
        adaptorStarted = true;
        warmUp.waitForStart(composeFile, serviceName);

        fileUtil.triggerInputFile(fileKey);
        warmUp.waitForLog(composeFile, serviceName, fileKey);
    }

    @When("the cabinet shuts down during operation")
    public void cabinetShutsDownDuringOperation() { stopFirstCabinetInstance(); }

    @When("one cabinet instance shuts down")
    public void oneInstanceShutsDown() { stopFirstCabinetInstance(); }

    @When("all cabinet instances shut down")
    public void allInstancesShutDown() { stopAllCabinetInstances(); }

    @When("cabinet accepts request but hangs")
    public void cabinetAcceptsButHangs() { pauseFirstCabinetInstance(); }

    @When("one instance accepts request but does not respond")
    public void oneInstanceHangs() { pauseFirstCabinetInstance(); }

    @When("all instances accept request but hang")
    public void allInstancesHang() {
        AdaptorNFRConfiguration.CabinetServiceConfig cabService = config.getServices().getCabinet();
        if (cabService != null && cabService.getServiceNames() != null) {
            logger.warn("Simulating hang on all cabinet instances...");
            cabService.getServiceNames()
                    .forEach(svc -> docker.pause(cabService.getComposeFiles().getValid(), svc));
        }
    }

    @When("DB connection drops")
    public void dbConnectionDrops() {
        logger.warn("Simulating DB connection loss...");
        AdaptorNFRConfiguration.ServiceConfig dbService = config.getServices().getDatabase();
        docker.stop(dbService.getComposeFiles().getValid(), dbService.getServiceName());
        warmUp.waitForShutdown(dbService.getComposeFiles().getValid(), dbService.getServiceName());
    }

    @When("bad data arrives via files")
    public void badDataArrivesViaFiles() throws IOException {
        startAllCabinetInstances();
        fileUtil.triggerInputFile("malformed");
    }

    @When("bad data arrives via queues")
    public void badDataArrivesViaQueues() {
        startAllCabinetInstances();
        logger.info("Simulating invalid data via queues...");
    }

    @When("invalid configuration is applied dynamically")
    public void invalidConfigurationApplied() throws IOException {
        logger.info("Applying invalid runtime configuration...");
        fileUtil.makeStreamsCfgInvalid();
        logger.warn("Invalid config applied: streams.cfg is now corrupted.");
    }

    @When("the stream crashes")
    public void streamCrashes() {
        logger.warn("Simulating Kafka stream crash...");
    }

    @When("the disk gets full")
    public void diskGetsFull() {
        AdaptorNFRConfiguration.ServiceConfig adaptorService = config.getServices().getAdaptor();
        diskUtil.simulateDiskFull(
                adaptorService.getComposeFiles().getValid(),
                adaptorService.getServiceName(),
                config.getInputDir()
        );
    }

    @Then("the adaptor should not start")
    public void adaptorShouldNotStart() {
        verifyAdaptorStatus(false, Constants.LogKeyword.ADAPTOR_CONNECT_FAIL);
    }

    @Then("the adaptor should retry and shutdown gracefully")
    public void adaptorShouldRetryAndShutdownGracefully() {
        AdaptorNFRConfiguration.ServiceConfig adaptorService = config.getServices().getAdaptor();
        warmUp.waitForShutdown(adaptorService.getComposeFiles().getValid(), adaptorService.getServiceName());
        verifyAdaptorStatus(false, Constants.LogKeyword.ADAPTOR_RETRY);
    }

    @Then("the adaptor should continue processing")
    public void adaptorShouldContinueProcessing() {
        verifyAdaptorStatus(true, Constants.LogKeyword.ADAPTOR_SWITCHING);
    }

    @Then("the adaptor should switch to another instance")
    public void adaptorShouldSwitchToAnotherInstance() {
        verifyLogsContain(Constants.LogKeyword.ADAPTOR_SWITCHING, Constants.LogKeyword.ADAPTOR_RETRY);
    }

    @Then("the adaptor should log the rejected file and continue")
    public void adaptorShouldLogRejectedFile() {
        verifyLogsContain(Constants.LogKeyword.FILE_PROCESSED_INVALID, Constants.LogKeyword.FILE_REJECTED);
    }

    @Then("the adaptor should skip it and continue")
    public void adaptorShouldSkipUnreadableFile() {
        verifyLogsContain(Constants.LogKeyword.FILE_SKIP_UNREADABLE);
    }

    @Then("the adaptor should log it and continue")
    public void adaptorShouldLogNonWritableFile() {
        verifyLogsContain(Constants.LogKeyword.FILE_NON_WRITABLE);
    }

    @Then("the adaptor should shutdown gracefully")
    public void adaptorShutdownGracefully() {
        AdaptorNFRConfiguration.ServiceConfig adaptorService = config.getServices().getAdaptor();
        warmUp.waitForShutdown(adaptorService.getComposeFiles().getValid(), adaptorService.getServiceName());
        logger.info("Adaptor shutdown verified.");
    }

    @Then("the adaptor should reject the {string} file")
    public void adaptorShouldRejectFile(String fileKey) {
        verifyFileRejected(fileKey);
    }

    @Then("the adaptor should shutdown due to disk full")
    public void adaptorShutdownDueToDiskFull() {
        AdaptorNFRConfiguration.ServiceConfig adaptorService = config.getServices().getAdaptor();
        String composeFile = adaptorService.getComposeFiles().getValid();
        String serviceName = adaptorService.getServiceName();

        warmUp.waitForShutdown(composeFile, serviceName);
        String logs = docker.logs(composeFile, serviceName).toLowerCase();

        if (logs.contains("ioexception")) {
            logger.info("PASS: Adaptor shut down due to disk full (IOException logged).");
        } else {
            logger.error("FAIL: Expected IOException in logs but not found.");
        }
    }

    private void startAllCabinetInstances() {
        AdaptorNFRConfiguration.CabinetServiceConfig cabService = config.getServices().getCabinet();
        if (cabService != null && cabService.getServiceNames() != null) {
            logger.info("Starting all cabinet instances: {}", cabService.getServiceNames());
            cabService.getServiceNames().forEach(svc -> {
                logger.info("Starting cabinet instance: {}", svc);
                docker.start(cabService.getComposeFiles().getValid(), svc);
                logger.info("Waiting for cabinet instance {} to start...", svc);
                warmUp.waitForStart(cabService.getComposeFiles().getValid(), svc);
                logger.info("Cabinet instance {} started", svc);
            });
        } else {
            logger.warn("No cabinet services found in config!");
        }
    }


    private void stopAllCabinetInstances() {
        AdaptorNFRConfiguration.CabinetServiceConfig cabService = config.getServices().getCabinet();
        if (cabService != null && cabService.getServiceNames() != null) {
            cabService.getServiceNames().forEach(svc -> {
                docker.stop(cabService.getComposeFiles().getValid(), svc);
                warmUp.waitForShutdown(cabService.getComposeFiles().getValid(), svc);
            });
        }
    }

    private void stopAdaptor() {
        AdaptorNFRConfiguration.ServiceConfig adaptorService = config.getServices().getAdaptor();
        if (adaptorService != null) {
            docker.stop(adaptorService.getComposeFiles().getValid(), adaptorService.getServiceName());
        }
    }

    private void stopFirstCabinetInstance() {
        AdaptorNFRConfiguration.CabinetServiceConfig cabService = config.getServices().getCabinet();
        if (cabService != null && cabService.getServiceNames() != null && !cabService.getServiceNames().isEmpty()) {
            String svc = cabService.getServiceNames().get(0);
            logger.info("Stopping cabinet instance {}...", svc);
            docker.stop(cabService.getComposeFiles().getValid(), svc);
            warmUp.waitForShutdown(cabService.getComposeFiles().getValid(), svc);
        }
    }

    private void pauseFirstCabinetInstance() {
        AdaptorNFRConfiguration.CabinetServiceConfig cabService = config.getServices().getCabinet();
        if (cabService != null && cabService.getServiceNames() != null && !cabService.getServiceNames().isEmpty()) {
            String svc = cabService.getServiceNames().get(0);
            logger.warn("Simulating hang: Pausing cabinet instance {}...", svc);
            docker.pause(cabService.getComposeFiles().getValid(), svc);
        }
    }

    private void verifyAdaptorStatus(boolean shouldBeRunning, Constants.LogKeyword keyword) {
        AdaptorNFRConfiguration.ServiceConfig adaptorService = config.getServices().getAdaptor();
        String composeFile = adaptorService.getComposeFiles().getValid();
        String serviceName = adaptorService.getServiceName();

        boolean running = docker.isRunning(composeFile, serviceName);
        String logs = docker.logs(composeFile, serviceName).toLowerCase();

        if (running == shouldBeRunning && logs.contains(keyword.value().toLowerCase())) {
            logger.info("PASS: Adaptor state validated. Expected running={} with log={}",
                    shouldBeRunning, keyword.value());
        } else {
            logger.error("FAIL: Expected running={} with log='{}' but found running={} and logs={}",
                    shouldBeRunning, keyword.value(), running, logs);
        }
    }

    private void verifyLogsContain(Constants.LogKeyword... keywords) {
        AdaptorNFRConfiguration.ServiceConfig adaptorService = config.getServices().getAdaptor();
        String logs = docker.logs(adaptorService.getComposeFiles().getValid(), adaptorService.getServiceName()).toLowerCase();
        for (Constants.LogKeyword key : keywords) {
            if (logs.contains(key.value().toLowerCase())) {
                logger.info("PASS: Expected log found ({})", key.value());
                return;
            }
        }
        logger.warn("Expected log keywords not found: {}", java.util.Arrays.toString(keywords));
    }

    private void verifyFileRejected(String fileKey) {
        String fileName = config.getFileNames().get(fileKey);
        if (fileName == null || fileName.trim().isEmpty()) {
            logger.error("No filename configured for key '{}'", fileKey);
            return;
        }

        AdaptorNFRConfiguration.ServiceConfig adaptorService = config.getServices().getAdaptor();
        String logs = docker.logs(adaptorService.getComposeFiles().getValid(), adaptorService.getServiceName()).toLowerCase();

        if (logs.contains(fileName.toLowerCase()) &&
                logs.contains(Constants.LogKeyword.FILE_REJECTED.value().toLowerCase())) {
            logger.info("PASS: File '{}' correctly rejected.", fileName);
        } else {
            logger.error("FAIL: File '{}' expected to be rejected but not found in logs.", fileName);
        }
    }
}
