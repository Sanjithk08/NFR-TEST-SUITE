package com.pelatro.nfr.test.suit.docker.parser.adaptor;

import com.pelatro.nfr.test.suit.common.Constants;
import com.pelatro.nfr.test.suit.config.AdaptorNFRConfiguration;
import com.pelatro.nfr.test.suit.docker.parser.DockerServiceParser;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.util.Map;

@SuppressWarnings("unchecked")
public abstract class AdaptorBaseComposeParser implements DockerServiceParser<AdaptorNFRConfiguration> {

    protected final Logger logger = LogManager.getLogger(AdaptorBaseComposeParser.class);

    @Override
    public void parseService(AdaptorNFRConfiguration config, File composeFile, Map<String, Object> yamlService) {
        if (yamlService == null) return;

        String containerName = (String) yamlService.get(Constants.Docker.ComposeKeys.CONTAINER_NAME);
        if (containerName != null) {
            logger.info("Detected {} container: {}", getServiceKey(), containerName);
        }

        handleVolumes(config, composeFile, yamlService);
    }

    protected String resolveHostPath(File composeFile, String hostPath) {
        if (hostPath.startsWith("./")) {
            return new File(composeFile.getParentFile(), hostPath.substring(2)).getAbsolutePath();
        }
        return new File(hostPath).getAbsolutePath();
    }
}
