package com.pelatro.nfr.test.suit.config;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.pelatro.nfr.test.suit.common.Constants;

import java.util.List;
import java.util.Map;

public class DownstreamNFRConfiguration {

    @JsonProperty(Constants.ConfigKeys.SERVICES)
    private Services services;

    @JsonProperty(Constants.ConfigKeys.FILE_NAMES)
    private Map<String, String> fileNames;

    @JsonProperty(Constants.ConfigKeys.WARM_UP)
    private WarmUpConfig warmUp;

    private String inputDir;
    private String touchDir;
    private String outputDir;
    private String configDir;
    private String rejectedDir;

    public Services getServices() { return services; }
    public void setServices(Services services) { this.services = services; }

    public Map<String, String> getFileNames() { return fileNames; }
    public void setFileNames(Map<String, String> fileNames) { this.fileNames = fileNames; }

    public WarmUpConfig getWarmUp() { return warmUp; }
    public void setWarmUp(WarmUpConfig warmUp) { this.warmUp = warmUp; }

    public String getInputDir() { return inputDir; }
    public void setInputDir(String inputDir) { this.inputDir = inputDir; }

    public String getTouchDir() { return touchDir; }
    public void setTouchDir(String touchDir) { this.touchDir = touchDir; }

    public String getOutputDir() { return outputDir; }
    public void setOutputDir(String outputDir) { this.outputDir = outputDir; }

    public String getConfigDir() { return configDir; }
    public void setConfigDir(String configDir) { this.configDir = configDir; }

    public String getRejectedDir() {
        return rejectedDir;
    }

    public void setRejectedDir(String rejectedDir) {
        this.rejectedDir = rejectedDir;
    }

    public static class Services {
        private ServiceConfig downstream;
        private ServiceConfig mockServer;
        private ServiceConfig database;

        public ServiceConfig getDownstream() { return downstream; }
        public void setDownstream(ServiceConfig downstream) { this.downstream = downstream; }

        public ServiceConfig getMockServer() { return mockServer; }
        public void setMockServer(ServiceConfig mockServer) { this.mockServer = mockServer; }

        public ServiceConfig getDatabase() { return database; }
        public void setDatabase(ServiceConfig database) { this.database = database; }
    }

    public static class ServiceConfig {
        @JsonProperty(Constants.ConfigKeys.COMPOSE_FILE)
        private ComposeFiles composeFiles;

        private String serviceName;
        private Map<String, String> environment;

        public ComposeFiles getComposeFiles() { return composeFiles; }
        public void setComposeFiles(ComposeFiles composeFiles) { this.composeFiles = composeFiles; }

        public String getServiceName() { return serviceName; }
        public Map<String, String> getEnvironment() { return environment; }

        public void setEnvironment(Map<String, String> environment) {
            this.environment = environment;
        }

        public void setServiceName(String serviceName) { this.serviceName = serviceName; }
    }

    public static class ComposeFiles {
        private String valid;
        private String invalid;

        public String getValid() { return valid; }
        public void setValid(String valid) { this.valid = valid; }

        public String getInvalid() { return invalid; }
        public void setInvalid(String invalid) { this.invalid = invalid; }
    }

    public static class WarmUpConfig {
        private int period;
        private int count;

        public int getPeriod() { return period; }
        public void setPeriod(int period) { this.period = period; }

        public int getCount() { return count; }
        public void setCount(int count) { this.count = count; }
    }
}
