package com.pelatro.nfr.test.suit.util.downstream;

import com.pelatro.nfr.test.suit.config.DownstreamNFRConfiguration;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.FileTime;

public class DownstreamFileUtil {

    private static final Logger logger = LogManager.getLogger(DownstreamFileUtil.class);
    private static final String SAMPLE_CFG_BAK = "sample_cfg.json.bak";

    private final DownstreamNFRConfiguration config;

    public DownstreamFileUtil(DownstreamNFRConfiguration config) {
        this.config = config;
    }

    // ---------------- File Trigger ----------------

    public void triggerInputFile(String fileKey) {
        if (config == null || config.getFileNames() == null) {
            logger.error("Configuration or file names map is null.");
            return;
        }

        String fileName = config.getFileNames().get(fileKey);
        if (fileName == null || fileName.isEmpty()) {
            logger.error("No file configured for key: {}", fileKey);
            return;
        }

        String inputDir = config.getInputDir();
        String touchDir = config.getTouchDir();

        if (inputDir == null || touchDir == null) {
            logger.error("Input or touch directory is null, cannot trigger input file.");
            return;
        }

        Path inputPath = Paths.get(inputDir, fileName);
        Path touchPath = Paths.get(touchDir, fileName);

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
            logger.error("Failed to copy '{}' to touch dir: {}", fileName, e.getMessage());
        }
    }

    // ---------------- sample_cfg.json Management ----------------

    public void backupSampleCfg() {
        File cfg = getSampleCfg();
        if (!cfg.exists()) {
            logger.warn("sample_cfg.json not found to backup");
            return;
        }
        File backup = new File(cfg.getParentFile(), SAMPLE_CFG_BAK);
        try {
            Files.copy(cfg.toPath(), backup.toPath(), StandardCopyOption.REPLACE_EXISTING);
            logger.info("Backup created for sample_cfg.json");
        } catch (IOException e) {
            logger.error("Failed to backup sample_cfg.json: {}", e.getMessage());
        }
    }

    public void makeSampleCfgInvalid() {
        File cfg = getSampleCfg();
        if (!cfg.exists()) {
            logger.error("sample_cfg.json not found to invalidate!");
            return;
        }

        backupSampleCfg();
        try (FileWriter fw = new FileWriter(cfg)) {
            fw.write("{ \"INVALID\": \"@@@###\" }");
            logger.warn("sample_cfg.json has been invalidated!");
        } catch (IOException e) {
            logger.error("Failed to invalidate sample_cfg.json: {}", e.getMessage());
        }
    }

    public void restoreSampleCfgBackup() {
        File cfg = getSampleCfg();
        File backup = new File(cfg.getParentFile(), SAMPLE_CFG_BAK);
        if (!backup.exists()) {
            logger.warn("Backup not found for sample_cfg.json, skipping restore");
            return;
        }

        try {
            Files.copy(backup.toPath(), cfg.toPath(), StandardCopyOption.REPLACE_EXISTING);
            logger.info("sample_cfg.json restored from backup");
        } catch (IOException e) {
            logger.error("Failed to restore sample_cfg.json backup: {}", e.getMessage());
        }
    }

    private File getSampleCfg() {
        if (config == null) {
            logger.error("Configuration is null in getSampleCfg.");
            return new File("sample_cfg.json");
        }

        String configDir = config.getConfigDir();
        String dcPath = null;
        if (config.getServices() != null && config.getServices().getDownstream() != null) {
            if (config.getServices().getDownstream().getEnvironment() != null) {
                dcPath = config.getServices().getDownstream().getEnvironment().get("dc");
            }
        }

        if (configDir == null) {
            logger.error("Config directory is null in downstream config.");
            return new File("sample_cfg.json");
        }

        if (dcPath == null) {
            logger.warn("'dc' path not found in downstream environment, using sample_cfg.json default filename.");
            return new File(configDir, "sample_cfg.json");
        }

        String fileName = Paths.get(dcPath).getFileName() != null ? Paths.get(dcPath).getFileName().toString() : "sample_cfg.json";
        return new File(configDir, fileName);
    }


    // ---------------- Helper Methods ----------------

    public void deleteConfiguredPaths() {
        deleteDir(config.getInputDir());
        deleteDir(config.getTouchDir());
        deleteDir(config.getRejectedDir());
    }

    private void deleteDir(String dirPath) {
        if (dirPath == null) {
            logger.warn("Directory path is null, skipping deletion.");
            return;
        }

        Path dir = Paths.get(dirPath);
        if (!Files.exists(dir)) return;
        try {
            Files.walk(dir)
                    .sorted((a, b) -> b.compareTo(a)) // delete children first
                    .map(Path::toFile)
                    .forEach(File::delete);
            logger.info("Deleted directory: {}", dir);
        } catch (IOException e) {
            logger.error("Failed to delete directory {}: {}", dir, e.getMessage());
        }
    }

    public void createUnreadableFile() throws IOException {
        if (config.getInputDir() == null) {
            logger.error("Input directory is null, cannot create unreadable file.");
            return;
        }

        Path file = Paths.get(config.getInputDir(), "unreadable.tmp");
        if (!Files.exists(file)) {
            Files.createFile(file);
        }

        boolean success = file.toFile().setReadable(false, false);
        logger.info("Created unreadable file: {} (setReadable success={})", file, success);
    }

    public void createNonWritableFile() throws IOException {
        if (config.getInputDir() == null) {
            logger.error("Input directory is null, cannot create non-writable file.");
            return;
        }

        Path file = Paths.get(config.getInputDir(), "nonwritable.tmp");
        if (!Files.exists(file)) {
            Files.createFile(file);
        }

        boolean success = file.toFile().setWritable(false, false);
        logger.info("Created non-writable file: {} (setWritable success={})", file, success);
    }

    public void verifyFileInRejected() {
        String rejectedDir = config.getRejectedDir();
        if (rejectedDir == null) {
            logger.error("Rejected directory path is null.");
            return;
        }

        File rejectedDirFile = new File(rejectedDir);
        File[] files = rejectedDirFile.listFiles();
        if (rejectedDirFile.exists() && files != null && files.length > 0) {
            logger.info("PASS: File moved to rejected folder.");
        } else {
            logger.error("FAIL: No file found in rejected folder.");
        }
    }

    public void verifyConfiguredDirsExist() {
        verifyDir(config.getInputDir());
        verifyDir(config.getTouchDir());
        verifyDir(config.getRejectedDir());
    }

    private void verifyDir(String dir) {
        if (dir == null) {
            logger.error("Directory path is null, cannot verify existence.");
            return;
        }
        File directory = new File(dir);
        if (directory.exists()) {
            logger.info("PASS: Directory exists -> {}", dir);
        } else {
            logger.error("FAIL: Expected directory missing -> {}", dir);
        }
    }
}
