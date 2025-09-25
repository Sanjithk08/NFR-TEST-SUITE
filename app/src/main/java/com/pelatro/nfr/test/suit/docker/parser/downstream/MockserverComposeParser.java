package com.pelatro.nfr.test.suit.docker.parser.downstream;

import com.pelatro.nfr.test.suit.common.Constants;
import com.pelatro.nfr.test.suit.config.DownstreamNFRConfiguration;
import com.pelatro.nfr.test.suit.docker.parser.BaseComposeParser;
import com.pelatro.nfr.test.suit.docker.parser.adaptor.AdaptorBaseComposeParser;

public class MockserverComposeParser extends BaseComposeParser<DownstreamNFRConfiguration> {
    @Override
    public String getServiceKey() {
        return Constants.ConfigKeys.MOCKSERVER;
    }
}
