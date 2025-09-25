package com.pelatro.nfr.test.suit.docker;

import com.pelatro.nfr.test.suit.common.Constants;
import com.pelatro.nfr.test.suit.config.DownstreamNFRConfiguration;
import com.pelatro.nfr.test.suit.docker.parser.DockerServiceParser;
import com.pelatro.nfr.test.suit.docker.parser.downstream.DownstreamComposeParser;
import com.pelatro.nfr.test.suit.docker.parser.adaptor.DatabaseComposeParser;
import com.pelatro.nfr.test.suit.docker.parser.downstream.MockserverComposeParser;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.yaml.snakeyaml.Yaml;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.*;

@SuppressWarnings("unchecked")
public final class DownstreamDockerComposeParser {

    private static final Logger logger = LogManager.getLogger(DownstreamDockerComposeParser.class);

    private static final List<DockerServiceParser> PARSERS = Arrays.asList(
            new DownstreamComposeParser(),
            new MockserverComposeParser(),
            new DatabaseComposeParser()
    );

    private DownstreamDockerComposeParser() {}

    public static void enrichConfigWithCompose(DownstreamNFRConfiguration config) {
        if (config == null || config.getServices() == null) {
            logger.error("Configuration or services is null. Cannot enrich config with compose files.");
            return;
        }

        for (DockerServiceParser parser : PARSERS) {
            DownstreamNFRConfiguration.ServiceConfig svc = getServiceConfig(config, parser.getServiceKey());
            if (svc == null || svc.getComposeFiles() == null) continue;

            // Parse valid compose file
            parseComposeFile(parser, svc.getComposeFiles().getValid(), config);

            // Parse invalid compose if present
            String invalidPath = svc.getComposeFiles().getInvalid();
            if (invalidPath != null && !invalidPath.trim().isEmpty()) {
                parseComposeFile(parser, invalidPath, config);
            }
        }

        validateMandatoryDirs(config);
    }

    @SuppressWarnings("unchecked")
    private static void parseComposeFile(DockerServiceParser parser, String composePath, DownstreamNFRConfiguration config) {
        if (composePath == null || composePath.trim().isEmpty()) {
            logger.warn("Compose file path is null or empty, skipping parsing.");
            return;
        }

        File file = new File(composePath);
        if (!file.exists()) {
            logger.warn("Compose file {} does not exist. Skipping...", composePath);
            return;
        }

        try (InputStream input = new FileInputStream(file)) {
            Map<String, Object> root = new Yaml().load(input);
            if (root == null) {
                logger.warn("Compose file {} is empty or invalid YAML.", composePath);
                return;
            }

            Map<String, Object> yamlServices = (Map<String, Object>) root.get(Constants.Docker.ComposeKeys.SERVICES);
            if (yamlServices == null || yamlServices.isEmpty()) {
                logger.warn("No services found in compose file {}", composePath);
                return;
            }

            DownstreamNFRConfiguration.ServiceConfig serviceConfig = getServiceConfig(config, parser.getServiceKey());
            if (serviceConfig == null) {
                logger.warn("No serviceConfig found for key {}. Skipping parsing of {}",
                        parser.getServiceKey(), composePath);
                return;
            }

            for (Map.Entry<String, Object> entry : yamlServices.entrySet()) {
                String yamlServiceName = entry.getKey();
                Map<String, Object> yamlService = (Map<String, Object>) entry.getValue();

                if (serviceConfig.getServiceName() == null || serviceConfig.getServiceName().isEmpty()) {
                    serviceConfig.setServiceName(yamlServiceName);
                    logger.info("Service '{}' resolved to docker service '{}'",
                            parser.getServiceKey(), yamlServiceName);
                }

                Object envObj = yamlService.get("environment");
                if (envObj instanceof List) {
                    Map<String, String> envMap = new HashMap<>();
                    for (Object envEntry : (List<?>) envObj) {
                        if (envEntry instanceof String) {
                            String line = (String) envEntry;
                            int idx = line.indexOf('=');
                            if (idx > 0 && idx < line.length() - 1) {
                                String key = line.substring(0, idx).trim();
                                String value = line.substring(idx + 1).trim();
                                envMap.put(key, value);
                            }
                        }
                    }
                    serviceConfig.setEnvironment(envMap);
                    logger.info("Environment variables parsed for {}: {}", yamlServiceName, envMap);
                }

                parser.handleVolumes(config, file, yamlService);
            }

        } catch (IOException e) {
            logger.error("Failed to parse compose file: {}", composePath, e);
        }
    }

    private static DownstreamNFRConfiguration.ServiceConfig getServiceConfig(DownstreamNFRConfiguration config, String key) {
        if (config == null || config.getServices() == null) return null;

        switch (key) {
            case Constants.ConfigKeys.DOWNSTREAM:
                return config.getServices().getDownstream();
            case Constants.ConfigKeys.MOCKSERVER:
                return config.getServices().getMockServer();
            case Constants.ConfigKeys.DATABASE:
                return config.getServices().getDatabase();
            default:
                return null;
        }
    }

    private static void validateMandatoryDirs(DownstreamNFRConfiguration config) {
        if (config.getInputDir() == null) {
            logger.error("Mandatory downstream input directory not found in docker-compose files.");
            throw new IllegalStateException(
                    "Mandatory downstream input directory not found in docker-compose files."
            );
        }
        logger.info("Input directory found: {}", config.getInputDir());

        if (config.getConfigDir() == null) {
            logger.warn("Downstream sample config JSON directory not detected.");
        } else {
            logger.info("Downstream sample config JSON resolved: {}", config.getConfigDir());
        }
    }
}
