package com.pelatro.nfr.test.suit.util.adaptor;

import com.pelatro.nfr.test.suit.config.AdaptorNFRConfiguration;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileTime;

public class FileUtil {
    private static final Logger logger = LogManager.getLogger(FileUtil.class);
    private final AdaptorNFRConfiguration config;

    public FileUtil(AdaptorNFRConfiguration config) {
        this.config = config;
    }

    public void triggerInputFile(String fileKey) {
        String fileName = config.getFileNames().get(fileKey);

        if (fileName == null || fileName.isEmpty()) {
            logger.error("No file configured for key: {}", fileKey);
            return;
        }

        Path inputPath = new File(config.getInputDir(), fileName).toPath();
        Path touchPath = new File(config.getTouchDir(), fileName).toPath();

        if (!Files.exists(inputPath)) {
            logger.error("Input file does not exist: {}", inputPath);
            return;
        }

        try {
            Files.createDirectories(touchPath.getParent());
            Files.copy(inputPath, touchPath, StandardCopyOption.REPLACE_EXISTING);
            Files.setLastModifiedTime(touchPath, FileTime.fromMillis(System.currentTimeMillis()));
            logger.info("File '{}' copied to touch path: {}", fileName, touchPath.toAbsolutePath());
        } catch (IOException e) {
            logger.error("Failed to copy '{}' to touch dir (possible disk full): {}", fileName, e.getMessage());
        }
    }

    private File getStreamsCfg() {
        String configDir = config.getConfigDir();
        if (configDir == null) {
            logger.error("Config directory is not resolved from docker-compose volumes!");
            return null;
        }
        return new File(configDir, "streams.cfg");
    }

    public void backupStreamsCfg() {
        File cfg = getStreamsCfg();
        if (cfg == null || !cfg.exists()) {
            logger.warn("streams.cfg not found to backup");
            return;
        }

        File backup = new File(cfg.getParentFile(), "streams.cfg.bak");
        try {
            Files.copy(cfg.toPath(), backup.toPath(), StandardCopyOption.REPLACE_EXISTING);
            logger.info("Backup created for streams.cfg");
        } catch (IOException e) {
            logger.error("Failed to backup streams.cfg: {}", e.getMessage());
        }
    }

    public void makeStreamsCfgInvalid() {
        File cfg = getStreamsCfg();
        if (cfg == null) return;

        backupStreamsCfg();
        try (FileWriter fw = new FileWriter(cfg)) {
            fw.write("INVALID=@@@###\n");
            logger.warn("streams.cfg has been invalidated!");
        } catch (IOException e) {
            logger.error("Failed to invalidate streams.cfg (disk full?): {}", e.getMessage());
        }
    }

    public void restoreStreamsCfgBackup() {
        File cfg = getStreamsCfg();
        if (cfg == null) return;

        File backup = new File(cfg.getParentFile(), "streams.cfg.bak");
        if (!backup.exists()) {
            logger.warn("Backup not found for streams.cfg, skipping restore");
            return;
        }

        try {
            Files.copy(backup.toPath(), cfg.toPath(), StandardCopyOption.REPLACE_EXISTING);
            logger.info("streams.cfg restored from backup");
        } catch (IOException e) {
            logger.error("Failed to restore streams.cfg backup: {}", e.getMessage());
        }
    }
}
