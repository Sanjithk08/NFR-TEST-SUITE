package com.pelatro.nfr.test.suit.common;

public class Constants {

    public static final class Docker {

        public static final class Commands {
            public static final String START = "docker-compose -f %s up -d %s";
            public static final String STOP = "docker-compose -f %s stop %s";
            public static final String REMOVE = "docker-compose -f %s rm -f %s";
            public static final String LOGS = "docker-compose -f %s logs --tail=100 %s";
            public static final String STATUS_RUNNING =
                    "docker-compose -f %s ps --services --filter 'status=running'";
            public static final String PAUSE = "docker-compose -f %s pause %s";
            public static final String UNPAUSE = "docker-compose -f %s unpause %s";
            public static final String EXEC = "docker-compose -f %s exec -T %s sh -c \"%s\"";
        }

        public static final class ComposeKeys {
            public static final String CONTAINER_NAME = "container_name";
            public static final String VOLUMES = "volumes";
            public static final String VOLUME_DELIMITER = ":";
            public static final String SERVICES = "services";
        }

        public static final class ContainerPaths {
            public static final String OUTPUT = "/output";
            public static final String INPUT = "/input/";
            public static final String TOUCH = "/input/touch/";
            public static final CharSequence CONFIG = "/lib/config";
            public static final CharSequence REJECT = "/lib/reject";
            public static final String PROCESSED = "/archive";
            public static final CharSequence LOGS = "/logs";
        }

        public static final class Process {
            public static final String BASH = "bash";
            public static final String CMD_FLAG = "-c";
        }
    }

    public static final class ConfigKeys {
        public static final String ADAPTOR = "adaptor";
        public static final String CABINET = "cabinet";
        public static final String FILE_NAMES = "file_names";
        public static final String WARM_UP = "warm_up";
        public static final String PERIOD = "period";
        public static final String COUNT = "count";
        public static final String COMPOSE_FILE = "compose_files";
        public static final String SERVICES = "services";
        public static final String DATABASE = "database";
        public static final String KAFKA_ADAPTOR = "kafka-adaptor";
        public static final String DOWNSTREAM = "downstream";
        public static final String MOCKSERVER = "mock-server";
        public static final String REQUEST_SCRIPTS = "request_scripts";
        public static final String UPSTREAM = "upstream";
        public static final String IN_STUB = "in-stub";
        public static final String CRM_STUB = "crm-stub";
        public static final String INPUT_PATH = "input_path";
    }

    public enum ServiceType {

        ADAPTOR("Running adaptor of type", "shutting down"),
        CABINET("Cabinet listener started", "shutting down"),
        DATABASE("database system is ready to accept connections", "database system is shut down"),
        GENERIC("started", "stopped");

        private final String startLog;
        private final String shutdownLog;

        ServiceType(String startLog, String shutdownLog) {
            this.startLog = startLog;
            this.shutdownLog = shutdownLog;
        }

        public String getStartLog() { return startLog; }
        public String getShutdownLog() { return shutdownLog; }

        public static ServiceType detect(String containerName) {
            if (containerName == null) return GENERIC;

            String lower = containerName.toLowerCase();

            if (lower.contains("adaptor")) return ADAPTOR;
            if (lower.contains("cabinet")) return CABINET;
            if (lower.contains("postgres") || lower.endsWith("-db")) return DATABASE;

            return GENERIC;
        }
    }

    public enum LogKeyword {
        ADAPTOR_CONNECT_FAIL("Could not connect to any of the cabinets"),
        ADAPTOR_RETRY("retry"),
        ADAPTOR_SWITCHING("switching"),
        FILE_PROCESSED_INVALID("processed invalid record"),
        FILE_REJECTED("rejected"),
        FILE_SKIP_UNREADABLE("unreadable"),
        FILE_NON_WRITABLE("non-writable"),
        ADAPTOR_SHUTDOWN("shutting down"), DB_RETRY("retry");

        private final String keyword;
        LogKeyword(String keyword) { this.keyword = keyword; }
        public String value() { return keyword; }
    }

    public static class Disk {
        public static final String CHECK_USAGE = "df -B1 %s | tail -1 | awk '{print $2, $3, $4}'";
        public static final String VERIFY_USAGE = "df -h %s";
        public static final String FILL_DISK =
                "fallocate -l %d %s/dummy_fill || dd if=/dev/zero of=%s/dummy_fill bs=1M count=%d";
        public static final String CLEANUP_DUMMY = "rm -f %s/dummy_fill";
    }

    public enum UpstreamServiceType {
        UPSTREAM("awcc-upstream", "Upstream service started", "Upstream service stopped"),
        IN_STUB("in-stub", "IN Stub ready", "IN Stub stopped"),
        CRM_STUB("crm-stub", "CRM Stub ready", "CRM Stub stopped");

        private final String serviceName;
        private final String startLog;
        private final String shutdownLog;

        UpstreamServiceType(String serviceName, String startLog, String shutdownLog) {
            this.serviceName = serviceName;
            this.startLog = startLog;
            this.shutdownLog = shutdownLog;
        }

        public static UpstreamServiceType detect(String serviceName) {
            if (serviceName == null) {
                throw new IllegalArgumentException("Service name cannot be null");
            }
            
            // Handle aliases and exact matches
            String normalized = serviceName.toLowerCase();
            
            // Check for exact matches first
            for (UpstreamServiceType type : values()) {
                if (type.serviceName.equalsIgnoreCase(serviceName)) {
                    return type;
                }
            }
            
            // Check for aliases
            if (normalized.equals("awsp") || normalized.contains("upstream")) {
                return UPSTREAM;
            }
            if (normalized.contains("in-stub") || normalized.equals("in-stub")) {
                return IN_STUB;
            }
            if (normalized.contains("crm-stub") || normalized.equals("crm-stub")) {
                return CRM_STUB;
            }
            
            throw new IllegalArgumentException("Unknown upstream service: " + serviceName);
        }

        public String getStartLog() { return startLog; }
        public String getShutdownLog() { return shutdownLog; }
    }

}
