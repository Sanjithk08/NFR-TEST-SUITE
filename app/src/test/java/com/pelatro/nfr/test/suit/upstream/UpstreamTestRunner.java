package com.pelatro.nfr.test.suit.upstream;

import io.cucumber.junit.Cucumber;
import io.cucumber.junit.CucumberOptions;
import org.junit.runner.RunWith;

@RunWith(Cucumber.class)
@CucumberOptions(
        features = "src/test/resources/features/upstream",
        glue = "com.pelatro.nfr.test.suit.upstream",
        plugin = {
                "pretty",
                "html:build/reports/cucumber/upstream/html",
                "json:build/reports/cucumber/upstream/report.json",
                "junit:build/reports/cucumber/upstream/junit.xml"
        },
        monochrome = true,
        tags = "@upstream"
)
public class UpstreamTestRunner {
}