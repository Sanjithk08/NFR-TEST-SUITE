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
    private final Path scriptsBasePath;
    private final Path configFilePath;
    private final Path configBackupPath;
    private final Path logsDirPath;

    public UpstreamRequestUtil(UpstreamNFRConfiguration config) {
        this.config = Objects.requireNonNull(config, "Configuration cannot be null");

        if (config.getInputPath() == null) {
            throw new IllegalArgumentException("Configuration's inputPath cannot be null");
        }
        this.scriptsBasePath = Paths.get(config.getInputPath());

        if (config.getConfigDir() == null) {
            throw new IllegalArgumentException("Configuration's configDir cannot be null");
        }
        this.configFilePath = Paths.get(config.getConfigDir(), CONFIG_FILE);
        this.configBackupPath = Paths.get(config.getConfigDir(), CONFIG_BACKUP);

        if (config.getLogsDir() == null) {
            throw new IllegalArgumentException("Configuration's logsDir cannot be null");
        }
        this.logsDirPath = Paths.get(config.getLogsDir());

        validatePaths();
        initialize();
    }

    private void validatePaths() {
        validateDirectory(scriptsBasePath, "Scripts base path");
        validateDirectory(configFilePath.getParent(), "Config directory");
        validateDirectory(logsDirPath, "Logs directory");
    }

    private void validateDirectory(Path path, String description) {
        if (!Files.isDirectory(path)) {
            throw new IllegalStateException(String.format("%s does not exist or is not a directory: %s", description, path));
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

        if (!Files.exists(scriptPath)) {
            throw new IllegalStateException("Script not found: " + scriptPath);
        }

        Process process = null;
        try {
            ProcessBuilder pb = new ProcessBuilder("sh", scriptPath.toString())
                    .directory(scriptsBasePath.toFile())
                    .redirectErrorStream(true);

            logger.debug("Executing script: " + scriptPath);
            process = pb.start();

            boolean completed = process.waitFor(SCRIPT_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            if (!completed) {
                throw new TimeoutException("Script execution timed out");
            }

            if (process.exitValue() != 0) {
                throw new IOException("Script failed with exit code: " + process.exitValue());
            }

            saveResponse(process);
        } catch (IOException | InterruptedException | TimeoutException e) {
            throw new RuntimeException("Script execution failed: " + scriptName, e);
        } finally {
            if (process != null) {
                process.destroy();
            }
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

    public void makeConfigInvalid() {
        try {
            Files.write(configFilePath,
                    "{\"invalid\":\"configuration\"}".getBytes(),
                    StandardOpenOption.TRUNCATE_EXISTING);
            logger.info("Made configuration invalid");
        } catch (IOException e) {
            throw new RuntimeException("Failed to invalidate config", e);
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
