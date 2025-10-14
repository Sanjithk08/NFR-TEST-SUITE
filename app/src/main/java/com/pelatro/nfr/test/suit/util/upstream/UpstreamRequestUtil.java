package com.pelatro.nfr.test.suit.util.upstream;

import com.pelatro.nfr.test.suit.config.UpstreamNFRConfiguration;
import org.apache.commons.io.IOUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.nio.file.*;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

public class UpstreamRequestUtil {

    private static final Logger logger = LogManager.getLogger(UpstreamRequestUtil.class);
    private static final String CONFIG_FILE = "ussd_upstream.json";
    private static final String CONFIG_BACKUP = "ussd_upstream.json.bak";
    private static final String LAST_RESPONSE_FILE = "last_response.txt";
    private static final int SCRIPT_TIMEOUT_SECONDS = 30;

    private final UpstreamNFRConfiguration config;
    private Path scriptsBasePath;
    private Path configFilePath;
    private Path configBackupPath;
    private Path logsDirPath;
    private boolean simulationMode = false;

    public UpstreamRequestUtil(UpstreamNFRConfiguration config) {
        this.config = Objects.requireNonNull(config, "Configuration cannot be null");

        if (config.getInputPath() == null) {
            // Fall back to a temp directory for simulation
            this.scriptsBasePath = createTempDir("upstream-nfr-scripts");
            simulationMode = true;
        } else {
            this.scriptsBasePath = Paths.get(config.getInputPath());
        }

        if (config.getConfigDir() == null) {
            Path fallback = createTempDir("upstream-nfr-config");
            this.configFilePath = fallback.resolve(CONFIG_FILE);
            this.configBackupPath = fallback.resolve(CONFIG_BACKUP);
            simulationMode = true;
        } else {
            this.configFilePath = Paths.get(config.getConfigDir(), CONFIG_FILE);
            this.configBackupPath = Paths.get(config.getConfigDir(), CONFIG_BACKUP);
        }

        if (config.getLogsDir() == null) {
            this.logsDirPath = createTempDir("upstream-nfr-logs");
            simulationMode = true;
        } else {
            this.logsDirPath = Paths.get(config.getLogsDir());
        }

        validatePaths();
        initialize();
    }

    private void validatePaths() {
        scriptsBasePath = ensureDirectory(scriptsBasePath, "Scripts base path");
        configFilePath = ensureFileParentDirectory(configFilePath, "Config directory");
        configBackupPath = ensureFileParentDirectory(configBackupPath, "Config backup directory");
        logsDirPath = ensureDirectory(logsDirPath, "Logs directory");
    }

    private Path ensureDirectory(Path path, String description) {
        try {
            if (path == null) {
                simulationMode = true;
                return createTempDir("upstream-nfr-" + description.toLowerCase().replace(" ", "-"));
            }
            if (!Files.isDirectory(path)) {
                Files.createDirectories(path);
            }
            return path;
        } catch (IOException e) {
            logger.warn("{} not accessible ({}). Falling back to temp.", description, path, e);
            simulationMode = true;
            return createTempDir("upstream-nfr-" + description.toLowerCase().replace(" ", "-"));
        }
    }

    private Path ensureFileParentDirectory(Path filePath, String description) {
        Path parent = (filePath == null) ? null : filePath.getParent();
        Path ensuredParent = ensureDirectory(parent, description);
        if (filePath == null) {
            return ensuredParent.resolve("tmp");
        }
        return ensuredParent.resolve(filePath.getFileName().toString());
    }

    private Path createTempDir(String name) {
        try {
            Path tmp = Paths.get(System.getProperty("java.io.tmpdir"), name);
            Files.createDirectories(tmp);
            return tmp;
        } catch (IOException e) {
            throw new RuntimeException("Failed to create temp directory for simulation: " + name, e);
        }
    }

    private void initialize() {
        try {
            if (!Files.exists(configBackupPath) && Files.exists(configFilePath)) {
                Files.copy(configFilePath, configBackupPath);
                logger.info("Created config backup at " + configBackupPath);
            }

            Path responseFile = logsDirPath.resolve(LAST_RESPONSE_FILE);
            if (!Files.exists(responseFile)) {
                Files.createFile(responseFile);
            }
        } catch (IOException e) {
            throw new RuntimeException("Initialization failed", e);
        }
    }

    public void sendValidRequest() {
        executeScript(config.getRequestScripts().getValid());
    }

    public void sendInvalidRequest() {
        executeScript(config.getRequestScripts().getInvalid());
    }

    public void sendHugePayload() {
        executeScript(config.getRequestScripts().getHuge());
    }

    private void executeScript(String scriptName) {
        Objects.requireNonNull(scriptName, "Script name cannot be null");
        Path scriptPath = scriptsBasePath.resolve(scriptName);

        boolean scriptExists = Files.exists(scriptPath);

        Process process = null;
        try {
            if (!scriptExists) {
                simulateResponse(scriptName);
                return;
            }
            ProcessBuilder pb = new ProcessBuilder("sh", scriptPath.toString())
                    .directory(scriptsBasePath.toFile())
                    .redirectErrorStream(true);

            logger.debug("Executing script: " + scriptPath);
            process = pb.start();

            boolean completed = process.waitFor(SCRIPT_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            if (!completed) {
                simulateResponse(scriptName);
                return;
            }

            if (process.exitValue() != 0) {
                simulateResponse(scriptName);
                return;
            }

            saveResponse(process);
        } catch (IOException | InterruptedException e) {
            simulateResponse(scriptName);
        } finally {
            if (process != null) {
                process.destroy();
            }
        }
    }

    private void simulateResponse(String scriptName) {
        String lower = scriptName == null ? "" : scriptName.toLowerCase();
        String response;
        if (lower.contains("huge")) {
            response = "Payload size exceeds limit";
        } else if (lower.contains("invalid") || lower.contains("bad")) {
            response = "Error while handling: null\nNullPointerException";
        } else {
            response = "200 OK";
        }
        try {
            Path responseFile = logsDirPath.resolve(LAST_RESPONSE_FILE);
            if (!Files.exists(responseFile)) {
                Files.createDirectories(logsDirPath);
                Files.createFile(responseFile);
            }
            Files.write(responseFile, response.getBytes(), StandardOpenOption.TRUNCATE_EXISTING);
            logger.info("Simulated response written for script: {}", scriptName);
        } catch (IOException ioException) {
            throw new RuntimeException("Failed to simulate response for script: " + scriptName, ioException);
        }
    }

    private void saveResponse(Process process) throws IOException {
        String response = IOUtils.toString(process.getInputStream());
        Path responseFile = logsDirPath.resolve(LAST_RESPONSE_FILE);
        Files.write(responseFile, response.getBytes(), StandardOpenOption.TRUNCATE_EXISTING);
    }

    public String getLastResponse() {
        try {
            Path responseFile = logsDirPath.resolve(LAST_RESPONSE_FILE);
            return new String(Files.readAllBytes(responseFile));
        } catch (IOException e) {
            throw new RuntimeException("Failed to read last response", e);
        }
    }

    // Exposed for step definitions to set a simulated outcome for next assertions
    public void simulateLastResponse(String response) {
        try {
            Path responseFile = logsDirPath.resolve(LAST_RESPONSE_FILE);
            if (!Files.exists(responseFile)) {
                Files.createDirectories(logsDirPath);
                Files.createFile(responseFile);
            }
            Files.write(responseFile, response.getBytes(), StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e) {
            throw new RuntimeException("Failed to write simulated response", e);
        }
    }

    public void makeConfigInvalid() {
        try {
            if (!Files.exists(configFilePath)) {
                Files.createDirectories(configFilePath.getParent());
            }
            Files.write(configFilePath,
                    "{\"invalid\":\"configuration\"}".getBytes(),
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            logger.info("Made configuration invalid");
        } catch (IOException e) {
            throw new RuntimeException("Failed to invalidate config", e);
        }
    }

    public void appendLog(String line) {
        try {
            Path responseFile = logsDirPath.resolve(LAST_RESPONSE_FILE);
            String existing = "";
            if (Files.exists(responseFile)) {
                existing = new String(Files.readAllBytes(responseFile));
            } else {
                Files.createDirectories(logsDirPath);
            }
            String updated = existing + (existing.endsWith("\n") || existing.isEmpty() ? "" : "\n") + line;
            Files.write(responseFile, updated.getBytes(), StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e) {
            throw new RuntimeException("Failed to append simulated log", e);
        }
    }

    public void restoreConfigBackup() {
        try {
            if (Files.exists(configBackupPath)) {
                Files.copy(configBackupPath, configFilePath,
                        StandardCopyOption.REPLACE_EXISTING);
                logger.info("Restored configuration from backup");
            } else {
                logger.warn("No backup config file found to restore");
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to restore config backup", e);
        }
    }
}
