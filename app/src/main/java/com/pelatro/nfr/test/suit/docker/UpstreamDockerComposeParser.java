package com.pelatro.nfr.test.suit.docker;

import com.pelatro.nfr.test.suit.common.Constants;
import com.pelatro.nfr.test.suit.config.UpstreamNFRConfiguration;
import com.pelatro.nfr.test.suit.docker.parser.DockerServiceParser;
import com.pelatro.nfr.test.suit.docker.parser.upstream.CRMStubComposeParser;
import com.pelatro.nfr.test.suit.docker.parser.upstream.InStubComposeParser;
import com.pelatro.nfr.test.suit.docker.parser.upstream.UpstreamComposeParser;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.yaml.snakeyaml.Yaml;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.*;

public final class UpstreamDockerComposeParser {

    private static final Logger logger = LogManager.getLogger(UpstreamDockerComposeParser.class);
    private static final List<DockerServiceParser> PARSERS = Arrays.asList(
            new UpstreamComposeParser(),
            new InStubComposeParser(),
            new CRMStubComposeParser()
    );

    private UpstreamDockerComposeParser() {}

    public static void enrichConfigWithCompose(UpstreamNFRConfiguration config) {
        if (config == null || config.getServices() == null) {
            logger.error("Configuration or services is null");
            throw new IllegalArgumentException("Configuration or services cannot be null");
        }

        for (DockerServiceParser parser : PARSERS) {
            enrichServiceCompose(config, parser);
        }

        validateMandatoryPaths(config);
    }

    private static void enrichServiceCompose(UpstreamNFRConfiguration config, DockerServiceParser parser) {
        UpstreamNFRConfiguration.ServiceConfig svc = getServiceConfig(config, parser.getServiceKey());
        if (svc == null || svc.getComposeFiles() == null || svc.getComposeFiles().getValid() == null) {
            logger.warn("No compose file configured for {}", parser.getServiceKey());
            return;
        }

        parseComposeFileAndExtractData(parser, svc.getComposeFiles().getValid(), config);
    }

    private static void parseComposeFileAndExtractData(DockerServiceParser parser, String composePath, UpstreamNFRConfiguration config) {
        try (InputStream input = new FileInputStream(new File(composePath))) {
            Map<String, Object> root = new Yaml().load(input);
            if (root == null) {
                logger.warn("Compose file {} is empty", composePath);
                return;
            }

            Map<String, Object> yamlServices = (Map<String, Object>) root.get(Constants.Docker.ComposeKeys.SERVICES);
            if (yamlServices == null || yamlServices.isEmpty()) {
                logger.warn("No services found in compose file {}", composePath);
                return;
            }

            populateServiceDetailsAndVolumes(parser, composePath, config, yamlServices);
        } catch (IOException e) {
            // In some environments (like CI or local development), the compose file may not be present.
            // Do not fail hard; continue without enrichment so tests can run in a simulated mode.
            logger.warn("Compose file not found or unreadable: {}. Proceeding without enrichment.", composePath, e);
            return;
        }
    }

    private static void populateServiceDetailsAndVolumes(DockerServiceParser parser, String composePath, UpstreamNFRConfiguration config, Map<String, Object> yamlServices) {
        UpstreamNFRConfiguration.ServiceConfig serviceConfig = getServiceConfig(config, parser.getServiceKey());

        for (Map.Entry<String, Object> entry : yamlServices.entrySet()) {
            String yamlServiceName = entry.getKey();
            Map<String, Object> yamlService = (Map<String, Object>) entry.getValue();

            if (serviceConfig.getServiceName() == null) {
                serviceConfig.setServiceName(yamlServiceName);
                logger.info("Service '{}' resolved to docker service '{}'", parser.getServiceKey(), yamlServiceName);
            }

            Map<String, String> env = parseEnvironment(yamlService);
            if (!env.isEmpty()) {
                serviceConfig.setEnvironment(env);
            }

            parser.handleVolumes(config, new File(composePath), yamlService);
        }
    }

    private static Map<String, String> parseEnvironment(Map<String, Object> yamlService) {
        Map<String, String> envMap = new HashMap<>();
        Object envObj = yamlService.get("environment");
        if (envObj instanceof List) {
            for (Object envEntry : (List<?>) envObj) {
                if (envEntry instanceof String) {
                    String[] parts = ((String) envEntry).split("=", 2);
                    if (parts.length == 2) {
                        envMap.put(parts[0].trim(), parts[1].trim());
                    }
                }
            }
        }
        return envMap;
    }

    private static UpstreamNFRConfiguration.ServiceConfig getServiceConfig(UpstreamNFRConfiguration config, String key) {
        switch (key) {
            case Constants.ConfigKeys.UPSTREAM: return config.getServices().getUpstream();
            case Constants.ConfigKeys.IN_STUB: return config.getServices().getInStub();
            case Constants.ConfigKeys.CRM_STUB: return config.getServices().getCrmStub();
            default:
                logger.warn("Unknown service key: {}", key);
                return null;
        }
    }

    private static void validateMandatoryPaths(UpstreamNFRConfiguration config) {
        if (config.getInputPath() == null) {
            throw new IllegalStateException("Mandatory upstream input path not configured");
        }
        if (config.getConfigDir() == null) {
            logger.warn("Upstream config directory not configured");
        }
        if (config.getLogsDir() == null) {
            logger.warn("Upstream logs directory not configured");
        }
    }
}
