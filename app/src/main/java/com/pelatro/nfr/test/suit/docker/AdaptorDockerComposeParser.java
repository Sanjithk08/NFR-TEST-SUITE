package com.pelatro.nfr.test.suit.docker;

import com.pelatro.nfr.test.suit.common.Constants;
import com.pelatro.nfr.test.suit.config.AdaptorNFRConfiguration;
import com.pelatro.nfr.test.suit.docker.parser.DockerServiceParser;
import com.pelatro.nfr.test.suit.docker.parser.adaptor.AdaptorComposeParser;
import com.pelatro.nfr.test.suit.docker.parser.adaptor.CabinetComposeParser;
import com.pelatro.nfr.test.suit.docker.parser.adaptor.DatabaseComposeParser;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.yaml.snakeyaml.Yaml;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.*;

@SuppressWarnings("unchecked")
public final class AdaptorDockerComposeParser {

    private static final Logger logger = LogManager.getLogger(AdaptorDockerComposeParser.class);

    private static final List<DockerServiceParser> PARSERS = Arrays.asList(
            new AdaptorComposeParser(),
            new CabinetComposeParser(),
            new DatabaseComposeParser()
    );

    private AdaptorDockerComposeParser() {}

    public static void enrichConfigWithCompose(AdaptorNFRConfiguration config) {
        if (config == null || config.getServices() == null) {
            logger.error("Configuration or services is null. Cannot enrich config with compose files.");
            return;
        }

        for (DockerServiceParser parser : PARSERS) {
            AdaptorNFRConfiguration.ServiceConfig svc = getServiceConfig(config, parser.getServiceKey());
            if (svc == null || svc.getComposeFiles() == null) continue;

            parseComposeFile(parser, svc.getComposeFiles().getValid(), config);
            parseComposeFile(parser, svc.getComposeFiles().getInvalid(), config);
        }

        validateMandatoryDirs(config);
    }

    @SuppressWarnings("unchecked")
    private static void parseComposeFile(DockerServiceParser parser, String composePath, AdaptorNFRConfiguration config) {
        if (composePath == null || composePath.trim().isEmpty()) {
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

            Map<String, Object> yamlServices =
                    (Map<String, Object>) root.get(Constants.Docker.ComposeKeys.SERVICES);

            if (yamlServices == null || yamlServices.isEmpty()) {
                logger.warn("No services found in compose file {}", composePath);
                return;
            }

            AdaptorNFRConfiguration.ServiceConfig serviceConfig = getServiceConfig(config, parser.getServiceKey());
            if (serviceConfig == null) {
                logger.warn("No serviceConfig found for key {}. Skipping parsing of {}",
                        parser.getServiceKey(), composePath);
                return;
            }

            for (Map.Entry<String, Object> entry : yamlServices.entrySet()) {
                String yamlServiceName = entry.getKey();
                Map<String, Object> yamlService = (Map<String, Object>) entry.getValue();

                if (serviceConfig instanceof AdaptorNFRConfiguration.CabinetServiceConfig) {
                    AdaptorNFRConfiguration.CabinetServiceConfig cabConfig = (AdaptorNFRConfiguration.CabinetServiceConfig) serviceConfig;
                    if (cabConfig.getServiceNames() == null) {
                        cabConfig.setServiceNames(new ArrayList<>());
                    }
                    if (!cabConfig.getServiceNames().contains(yamlServiceName)) {
                        cabConfig.getServiceNames().add(yamlServiceName);
                        logger.info("Cabinet service instance detected: {}", yamlServiceName);
                    }
                }
                else if (serviceConfig.getServiceName() == null) {
                    serviceConfig.setServiceName(yamlServiceName);
                    logger.info("Service '{}' resolved to docker service '{}'",
                            parser.getServiceKey(), yamlServiceName);
                }

                parser.handleVolumes(config, file, yamlService);
            }

        } catch (IOException e) {
            logger.error("Failed to parse compose file: {}", composePath, e);
        }
    }


    private static AdaptorNFRConfiguration.ServiceConfig getServiceConfig(AdaptorNFRConfiguration config, String key) {
        switch (key) {
            case Constants.ConfigKeys.ADAPTOR: return config.getServices().getAdaptor();
            case  Constants.ConfigKeys.CABINET: return config.getServices().getCabinet();
            case Constants.ConfigKeys.DATABASE: return config.getServices().getDatabase();
            case Constants.ConfigKeys.KAFKA_ADAPTOR: return config.getServices().getKafkaAdaptor();
            default: return null;
        }
    }

    private static void validateMandatoryDirs(AdaptorNFRConfiguration config) {
        if (config.getInputDir() == null || config.getTouchDir() == null || config.getOutputDir() == null) {
            throw new IllegalStateException(
                    "Mandatory adaptor input/touch/output volumes not found in docker-compose files."
            );
        }

        if (config.getConfigDir() == null) {
            logger.warn("Adaptor config directory not detected. Invalid config scenarios may fail.");
        } else {
            logger.info("Adaptor config directory resolved: {}", config.getConfigDir());
        }
    }
}
