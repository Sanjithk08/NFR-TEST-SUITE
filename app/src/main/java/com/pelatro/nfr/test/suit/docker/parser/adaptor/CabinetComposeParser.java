package com.pelatro.nfr.test.suit.docker.parser.adaptor;

import com.pelatro.nfr.test.suit.common.Constants;
import com.pelatro.nfr.test.suit.config.AdaptorNFRConfiguration;
import com.pelatro.nfr.test.suit.docker.parser.BaseComposeParser;

public class CabinetComposeParser extends BaseComposeParser<AdaptorNFRConfiguration> {
    @Override
    public String getServiceKey() {
        return Constants.ConfigKeys.CABINET;
    }
}
