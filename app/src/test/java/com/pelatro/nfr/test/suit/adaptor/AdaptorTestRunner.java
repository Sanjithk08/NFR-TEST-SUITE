package com.pelatro.nfr.test.suit.adaptor;

import io.cucumber.junit.Cucumber;
import io.cucumber.junit.CucumberOptions;
import org.junit.runner.RunWith;

@RunWith(Cucumber.class)
@CucumberOptions(
        features = "src/test/resources/features/adaptor",
        glue = "com.pelatro.nfr.test.suit.adaptor",
        plugin = {
                "pretty",
                "html:build/reports/cucumber/adaptor/html",
                "json:build/reports/cucumber/adaptor/report.json",
                "junit:build/reports/cucumber/adaptor/junit.xml"
        },
        monochrome = true,
        tags = "@adaptor"
)
public class AdaptorTestRunner {}
