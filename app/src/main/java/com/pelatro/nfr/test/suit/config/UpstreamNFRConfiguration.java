package com.pelatro.nfr.test.suit.config;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Map;

public class UpstreamNFRConfiguration {

    @JsonProperty("services")
    private Services services;

    @JsonProperty("warm_up")
    private WarmUpConfig warmUp;

    @JsonProperty("input-path")
    private String inputPath;

    @JsonProperty("config_dir")
    private String configDir;

    @JsonProperty("logs_dir")
    private String logsDir;

    @JsonProperty("request_scripts")
    private RequestScripts requestScripts;


    public Services getServices() {
        return services;
    }

    public void setServices(Services services) {
        this.services = services;
    }

    public WarmUpConfig getWarmUp() {
        return warmUp;
    }

    public void setWarmUp(WarmUpConfig warmUp) {
        this.warmUp = warmUp;
    }

    public String getInputPath() {
        return inputPath;
    }

    public void setInputPath(String inputPath) {
        this.inputPath = inputPath;
    }


    public RequestScripts getRequestScripts() {
        return requestScripts;
    }

    public void setRequestScripts(RequestScripts requestScripts) {
        this.requestScripts = requestScripts;
    }

    public String getConfigDir() {
        return configDir;
    }

    public void setConfigDir(String configDir) {
        this.configDir = configDir;
    }

    public String getLogsDir() {
        return logsDir;
    }

    public void setLogsDir(String logsDir) {
        this.logsDir = logsDir;
    }

    public static class Services {

        @JsonProperty("upstream")
        private ServiceConfig upstream;

        @JsonProperty("inStub")
        private ServiceConfig inStub;

        @JsonProperty("crmStub")
        private ServiceConfig crmStub;

        public ServiceConfig getUpstream() {
            return upstream;
        }

        public void setUpstream(ServiceConfig upstream) {
            this.upstream = upstream;
        }

        public ServiceConfig getInStub() {
            return inStub;
        }

        public void setInStub(ServiceConfig inStub) {
            this.inStub = inStub;
        }

        public ServiceConfig getCrmStub() {
            return crmStub;
        }

        public void setCrmStub(ServiceConfig crmStub) {
            this.crmStub = crmStub;
        }
    }

    public static class ServiceConfig {

        @JsonProperty("compose_files")
        private ComposeFiles composeFiles;

        private String serviceName;

        private Map<String, String> environment;

        public ComposeFiles getComposeFiles() {
            return composeFiles;
        }

        public void setComposeFiles(ComposeFiles composeFiles) {
            this.composeFiles = composeFiles;
        }

        public String getServiceName() {
            return serviceName;
        }

        public void setServiceName(String serviceName) {
            this.serviceName = serviceName;
        }

        public Map<String, String> getEnvironment() {
            return environment;
        }

        public void setEnvironment(Map<String, String> environment) {
            this.environment = environment;
        }
    }

    public static class ComposeFiles {

        private String valid;
        private String invalid;

        public String getValid() {
            return valid;
        }

        public void setValid(String valid) {
            this.valid = valid;
        }

        public String getInvalid() {
            return invalid;
        }

        public void setInvalid(String invalid) {
            this.invalid = invalid;
        }
    }

    public static class WarmUpConfig {

        private int period;
        private int count;

        public int getPeriod() {
            return period;
        }

        public void setPeriod(int period) {
            this.period = period;
        }

        public int getCount() {
            return count;
        }

        public void setCount(int count) {
            this.count = count;
        }
    }

    public static class RequestScripts {

        @JsonProperty("valid")
        private String valid;

        @JsonProperty("invalid")
        private String invalid;

        @JsonProperty("huge")
        private String huge;

        public String getValid() {
            return valid;
        }

        public void setValid(String valid) {
            this.valid = valid;
        }

        public String getInvalid() {
            return invalid;
        }

        public void setInvalid(String invalid) {
            this.invalid = invalid;
        }

        public String getHuge() {
            return huge;
        }

        public void setHuge(String huge) {
            this.huge = huge;
        }
    }
}
