package com.pelatro.nfr.test.suit.docker;

import com.pelatro.nfr.test.suit.common.Constants;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;

public class DockerManager implements Docker {

    private static final Logger logger = LogManager.getLogger(DockerManager.class);

    @Override
    public void start(String composeFile, String serviceName) {
        execute(String.format(Constants.Docker.Commands.START, composeFile, serviceName));
    }

    @Override
    public void stop(String composeFile, String serviceName) {
        execute(String.format(Constants.Docker.Commands.STOP, composeFile, serviceName));
    }

    @Override
    public void remove(String composeFile, String serviceName) {
        execute(String.format(Constants.Docker.Commands.REMOVE, composeFile, serviceName));
    }

    @Override
    public String logs(String composeFile, String serviceName) {
        return executeWithOutput(String.format(Constants.Docker.Commands.LOGS, composeFile, serviceName));
    }

    @Override
    public boolean isRunning(String composeFile, String serviceName) {
        String output = executeWithOutput(
                String.format(Constants.Docker.Commands.STATUS_RUNNING, composeFile)
        );
        return output.contains(serviceName);
    }

    @Override
    public void pause(String composeFile, String serviceName) {
        execute(String.format(Constants.Docker.Commands.PAUSE, composeFile, serviceName));
    }

    @Override
    public void unpause(String composeFile, String serviceName) {
        execute(String.format(Constants.Docker.Commands.UNPAUSE, composeFile, serviceName));
    }

    @Override
    public String exec(String composeFile, String serviceName, String command) {
        return executeWithOutput(
                String.format(Constants.Docker.Commands.EXEC, composeFile, serviceName, command)
        );
    }

    private void execute(String command) {
        try {
            logger.info("Executing: {}", command);
            Process process = new ProcessBuilder(Constants.Docker.Process.BASH,
                    Constants.Docker.Process.CMD_FLAG,
                    command)
                    .redirectErrorStream(true)
                    .start();
            process.waitFor();
        } catch (IOException | InterruptedException e) {
            logger.error("Docker command failed: {}", command, e);
            Thread.currentThread().interrupt();
        }
    }

    private String executeWithOutput(String command) {
        StringBuilder sb = new StringBuilder();
        try {
            Process process = new ProcessBuilder(Constants.Docker.Process.BASH,
                    Constants.Docker.Process.CMD_FLAG,
                    command)
                    .redirectErrorStream(true)
                    .start();

            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line).append("\n");
                }
            }
            process.waitFor();
        } catch (IOException | InterruptedException e) {
            logger.error("Docker command failed: {}", command, e);
            Thread.currentThread().interrupt();
        }
        return sb.toString();
    }
}
