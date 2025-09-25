package com.pelatro.nfr.test.suit.docker.parser.upstream;


import com.pelatro.nfr.test.suit.common.Constants;
import com.pelatro.nfr.test.suit.config.UpstreamNFRConfiguration;
import com.pelatro.nfr.test.suit.docker.parser.BaseComposeParser;

import java.io.File;
import java.util.List;
import java.util.Map;

public class UpstreamComposeParser extends BaseComposeParser<UpstreamNFRConfiguration> {

    @Override
    public String getServiceKey() {
        return Constants.ConfigKeys.UPSTREAM;
    }

    @Override
    public void handleVolumes(UpstreamNFRConfiguration config, File composeFile, Map<String, Object> yamlService) {
        List<String> volumes = (List<String>) yamlService.get(Constants.Docker.ComposeKeys.VOLUMES);
        if (volumes == null) return;

        for (String volume : volumes) {
            String[] parts = volume.split(Constants.Docker.ComposeKeys.VOLUME_DELIMITER);
            if (parts.length != 2) continue;

            String hostPath = resolveHostPath(composeFile, parts[0]);
            String containerPath = parts[1];

            if (containerPath.startsWith("/app") && containerPath.contains("/config")) {
                config.setConfigDir(hostPath);
                logger.info("Config directory set to: {}", hostPath);
            }
            if (containerPath.startsWith("/app") && containerPath.contains("/logs")) {
                config.setLogsDir(hostPath);
                logger.info("Logs directory set to: {}", hostPath);
            }

        }
    }


}
