package com.pelatro.nfr.test.suit.docker.parser.upstream;

import com.pelatro.nfr.test.suit.common.Constants;
import com.pelatro.nfr.test.suit.config.UpstreamNFRConfiguration;
import com.pelatro.nfr.test.suit.docker.parser.BaseComposeParser;

import java.io.File;
import java.util.Map;

public class CRMStubComposeParser extends BaseComposeParser<UpstreamNFRConfiguration> {

    @Override
    public String getServiceKey() {
        return Constants.ConfigKeys.CRM_STUB;
    }

    @Override
    public void handleVolumes(UpstreamNFRConfiguration config, File composeFile, Map<String, Object> yamlService) {
        // No volume handling needed for crm-stub
    }
}