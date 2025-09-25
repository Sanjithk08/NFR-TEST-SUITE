package com.pelatro.nfr.test.suit.config;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.pelatro.nfr.test.suit.common.Constants;

import java.util.List;
import java.util.Map;

public class AdaptorNFRConfiguration {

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

    public static class Services {
        private ServiceConfig adaptor;
        private CabinetServiceConfig cabinet;
        private ServiceConfig database;

        @JsonProperty(Constants.ConfigKeys.KAFKA_ADAPTOR)
        private ServiceConfig kafkaAdaptor;

        public ServiceConfig getAdaptor() { return adaptor; }
        public void setAdaptor(ServiceConfig adaptor) { this.adaptor = adaptor; }

        public CabinetServiceConfig getCabinet() { return cabinet; }
        public void setCabinet(CabinetServiceConfig cabinet) { this.cabinet = cabinet; }

        public ServiceConfig getDatabase() { return database; }
        public void setDatabase(ServiceConfig database) { this.database = database; }

        public ServiceConfig getKafkaAdaptor() { return kafkaAdaptor; }
        public void setKafkaAdaptor(ServiceConfig kafkaAdaptor) { this.kafkaAdaptor = kafkaAdaptor; }
    }

    public static class ServiceConfig {
        @JsonProperty(Constants.ConfigKeys.COMPOSE_FILE)
        private ComposeFiles composeFiles;

        private String serviceName;

        public ComposeFiles getComposeFiles() { return composeFiles; }
        public void setComposeFiles(ComposeFiles composeFiles) { this.composeFiles = composeFiles; }

        public String getServiceName() { return serviceName; }
        public void setServiceName(String serviceName) { this.serviceName = serviceName; }
    }

    public static class CabinetServiceConfig extends ServiceConfig {
        private List<String> serviceNames;

        public List<String> getServiceNames() { return serviceNames; }
        public void setServiceNames(List<String> serviceNames) { this.serviceNames = serviceNames; }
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
