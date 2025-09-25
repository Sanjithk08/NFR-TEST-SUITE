package com.pelatro.nfr.test.suit.docker.parser.downstream;

import com.pelatro.nfr.test.suit.common.Constants;
import com.pelatro.nfr.test.suit.config.DownstreamNFRConfiguration;
import com.pelatro.nfr.test.suit.docker.parser.BaseComposeParser;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.util.List;
import java.util.Map;

public class DownstreamComposeParser extends BaseComposeParser<DownstreamNFRConfiguration> {

    private static final Logger logger = LogManager.getLogger(DownstreamComposeParser.class);

    @Override
    public String getServiceKey() {
        return Constants.ConfigKeys.DOWNSTREAM;
    }

    @Override
    public void handleVolumes(DownstreamNFRConfiguration config, File composeFile, Map<String, Object> yamlService) {
        List<String> volumes = (List<String>) yamlService.get(Constants.Docker.ComposeKeys.VOLUMES);
        if (volumes == null || config == null) {
            logger.warn("No volumes or config null in handleVolumes");
            return;
        }

        for (String volume : volumes) {
            String[] parts = volume.split(Constants.Docker.ComposeKeys.VOLUME_DELIMITER);
            if (parts.length != 2) {
                logger.debug("Skipping volume mapping '{}', invalid format", volume);
                continue;
            }

            String hostPath = resolveHostPath(composeFile, parts[0]);
            String containerPath = parts[1];

            logger.debug("Volume mapping: Host='{}', Container='{}'", hostPath, containerPath);

            if (containerPath.contains(Constants.Docker.ContainerPaths.INPUT) ||
                    containerPath.contains(Constants.Docker.ContainerPaths.PROCESSED)) {
                config.setInputDir(hostPath);
                config.setTouchDir(hostPath);
                logger.info("Input and Touch directory set to: {}", hostPath);
            } else if (containerPath.contains(Constants.Docker.ContainerPaths.CONFIG)) {
                config.setConfigDir(hostPath);
                logger.info("Config directory resolved: {}", hostPath);
            } else if (containerPath.contains(Constants.Docker.ContainerPaths.REJECT)) {
                config.setRejectedDir(hostPath);
                logger.info("Reject directory resolved: {}", hostPath);
            }
        }
    }

}
