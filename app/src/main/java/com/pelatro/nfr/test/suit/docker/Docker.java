package com.pelatro.nfr.test.suit.docker;

public interface Docker {

    void start(String composeFile, String serviceName);

    void stop(String composeFile, String serviceName);

    void remove(String composeFile, String serviceName);

    String logs(String composeFile, String serviceName);

    boolean isRunning(String composeFile, String serviceName);
    void pause(String composeFile, String serviceName);
    void unpause(String composeFile, String serviceName);
    String exec(String composeFile, String serviceName, String command);
}
