package com.pelatro.nfr.test.suit.docker.parser.adaptor;

import com.pelatro.nfr.test.suit.common.Constants;
import com.pelatro.nfr.test.suit.docker.parser.BaseComposeParser;

public class DatabaseComposeParser extends BaseComposeParser<AdaptorComposeParser> {
    @Override
    public String getServiceKey() {
        return Constants.ConfigKeys.DATABASE;
    }
}
