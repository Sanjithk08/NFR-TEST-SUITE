package com.pelatro.nfr.test.suit.downstream;

import io.cucumber.junit.Cucumber;
import io.cucumber.junit.CucumberOptions;
import org.junit.runner.RunWith;

@RunWith(Cucumber.class)
@CucumberOptions(
        features = "src/test/resources/features/downstream",
        glue = "com.pelatro.nfr.test.suit.downstream",
        plugin = {
                "pretty",
                "html:build/reports/cucumber/downstream/html",
                "json:build/reports/cucumber/downstream/report.json",
                "junit:build/reports/cucumber/downstream/junit.xml"
        },
        monochrome = true,
        tags = "@downstream"
)
public class DownstreamTestRunner {}
