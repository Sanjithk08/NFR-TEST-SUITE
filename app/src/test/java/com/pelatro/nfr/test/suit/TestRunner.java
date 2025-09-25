package com.pelatro.nfr.test.suit;

import io.cucumber.junit.Cucumber;
import io.cucumber.junit.CucumberOptions;
import org.junit.runner.RunWith;

@RunWith(Cucumber.class)
@CucumberOptions(
        features = "src/test/resources/features",
        glue = {
                "com.pelatro.nfr.test.suit.adaptor",
                "com.pelatro.nfr.test.suit.downstream"
        },
        plugin = {
                "pretty",
                "html:build/reports/cucumber/html",
                "json:build/reports/cucumber/report.json",
                "junit:build/reports/cucumber/junit.xml"
        },
        monochrome = true,
        tags = "@adaptor or @downstream or @upstream"
)
public class TestRunner { }
