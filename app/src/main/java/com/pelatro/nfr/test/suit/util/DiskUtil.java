package com.pelatro.nfr.test.suit.util;

import com.pelatro.nfr.test.suit.common.Constants;
import com.pelatro.nfr.test.suit.docker.Docker;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class DiskUtil {

    private static final Logger logger = LogManager.getLogger(DiskUtil.class);
    private final Docker docker;

    public DiskUtil(Docker docker) {
        this.docker = docker;
    }

    public void simulateDiskFull(String composeFile, String serviceName, String inputPath) {
        if (inputPath == null || inputPath.isEmpty()) {
            logger.error("Input path is null or empty, cannot simulate disk full.");
            return;
        }
        try {
            String dfOutput = docker.exec(
                    composeFile, serviceName,
                    String.format(Constants.Disk.CHECK_USAGE, inputPath)
            ).trim();

            logger.info("Disk usage for {}: {}", inputPath, dfOutput);

            String[] lines = dfOutput.split("\n");
            if (lines.length < 2) {
                logger.error("Unexpected df output, not enough lines: {}", dfOutput);
                return;
            }
            String[] parts = lines[1].trim().split("\\s+");
            if (parts.length < 4) {
                logger.error("Unexpected df output format line: {}", lines[1]);
                return;
            }

            long free = 0L;
            try {
                free = Long.parseLong(parts[3]) * 1024; // Convert KB to bytes if needed
            } catch (NumberFormatException e) {
                logger.error("Failed to parse free space from df output: {}", parts[3], e);
                return;
            }


            logger.info("Free space (bytes): {}", free);
            long allocateSize = free - (10 * 1024 * 1024);  // Leave 10MB free

            if (allocateSize <= 0) {
                logger.warn("Not enough free space to simulate disk full.");
                return;
            }

            String fillCommand = String.format(
                    Constants.Disk.FILL_DISK,
                    allocateSize, inputPath, inputPath, allocateSize / (1024 * 1024)
            );

            logger.warn("Filling {} with dummy file of {} bytes...", inputPath, allocateSize);
            docker.exec(composeFile, serviceName, fillCommand);

            String dfAfter = docker.exec(
                    composeFile, serviceName,
                    String.format(Constants.Disk.VERIFY_USAGE, inputPath)
            ).trim();
            logger.info("Disk usage after fill:\n{}", dfAfter);

        } catch (Exception e) {
            logger.error("Failed to simulate disk full in {}", inputPath, e);
        }
    }


    public void cleanupDiskFill(String composeFile, String serviceName, String inputPath) {
        try {
            docker.exec(
                    composeFile, serviceName,
                    String.format(Constants.Disk.CLEANUP_DUMMY, inputPath)
            );
            logger.info("Cleaned up dummy_fill file in {}", inputPath);
        } catch (Exception e) {
            logger.error("Failed to clean up dummy file in {}", inputPath, e);
        }
    }
}
