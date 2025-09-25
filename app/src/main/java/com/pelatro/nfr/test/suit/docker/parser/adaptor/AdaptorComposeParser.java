package com.pelatro.nfr.test.suit.docker.parser.adaptor;

import com.pelatro.nfr.test.suit.common.Constants;
import com.pelatro.nfr.test.suit.config.AdaptorNFRConfiguration;
import com.pelatro.nfr.test.suit.docker.parser.BaseComposeParser;

import java.io.File;
import java.util.List;
import java.util.Map;

@SuppressWarnings("unchecked")
public class AdaptorComposeParser extends BaseComposeParser<AdaptorNFRConfiguration> {

    @Override
    public String getServiceKey() {
        return Constants.ConfigKeys.ADAPTOR;
    }

    @Override
    public void handleVolumes(AdaptorNFRConfiguration config, File composeFile, Map<String, Object> yamlService) {
        List<String> volumes = (List<String>) yamlService.get(Constants.Docker.ComposeKeys.VOLUMES);
        if (volumes == null) return;

        for (String volume : volumes) {
            String[] parts = volume.split(Constants.Docker.ComposeKeys.VOLUME_DELIMITER);
            if (parts.length != 2) continue;

            String hostPath = resolveHostPath(composeFile, parts[0]);
            String containerPath = parts[1];

            if (containerPath.contains(Constants.Docker.ContainerPaths.TOUCH)) {
                config.setTouchDir(hostPath);
                logger.info("Touch directory resolved: {}", hostPath);
            } else if (containerPath.contains(Constants.Docker.ContainerPaths.INPUT)) {
                config.setInputDir(hostPath);
                logger.info("Input directory resolved: {}", hostPath);
            } else if (containerPath.contains(Constants.Docker.ContainerPaths.OUTPUT)) {
                config.setOutputDir(hostPath);
                logger.info("Output directory resolved: {}", hostPath);
            } else if (containerPath.contains(Constants.Docker.ContainerPaths.CONFIG)) {
                config.setConfigDir(hostPath);
                logger.info("Config directory resolved: {}", hostPath);
            }
        }
    }
}
