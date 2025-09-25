package com.pelatro.nfr.test.suit.config;

import com.pelatro.nfr.test.suit.docker.AdaptorDockerComposeParser;
import com.pelatro.nfr.test.suit.docker.DownstreamDockerComposeParser;
import com.pelatro.nfr.test.suit.docker.UpstreamDockerComposeParser;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class GlobalConfig {
    private static final Logger logger = LogManager.getLogger(GlobalConfig.class);

    private static Object config;

    private GlobalConfig() {}

    @SuppressWarnings("unchecked")
    public static <T> T getConfig(Class<T> type) {
        if (config == null) {
            String configPath = System.getProperty("config.file");
            if (configPath == null || configPath.isEmpty()) {
                throw new IllegalStateException("Please provide config via -Dconfig.file=<path>");
            }
            logger.info("Loading configuration from {}", configPath);
            config = new ConfigLoader().load(configPath, type);

            if (config instanceof AdaptorNFRConfiguration) {
                AdaptorDockerComposeParser.enrichConfigWithCompose((AdaptorNFRConfiguration) config);
            } else if (config instanceof DownstreamNFRConfiguration) {
                DownstreamDockerComposeParser.enrichConfigWithCompose((DownstreamNFRConfiguration) config);
            } else if (config instanceof UpstreamNFRConfiguration) {
                UpstreamDockerComposeParser.enrichConfigWithCompose((UpstreamNFRConfiguration) config);
            }
        }

        return (T) config;
    }
}