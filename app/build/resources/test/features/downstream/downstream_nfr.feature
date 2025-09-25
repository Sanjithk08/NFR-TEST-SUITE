@downstream
Feature: Downstream NFR

  Scenario: Bad data suddenly arrives (Files)
    Given the downstream service is running
    When bad data arrives via files
    Then the downstream should reject the invalid record
    And the downstream should continue processing other files

  Scenario: Invalid configuration at startup
    Given the downstream has an invalid configuration at startup
    When the downstream service starts
    Then the downstream should refuse to start
    And the logs should contain "configuration error"

  Scenario: Invalid configuration updates at runtime
    Given the downstream service is running
    When an invalid configuration is applied at runtime
    Then the downstream should ignore the invalid configuration
    And the logs should indicate the error
    And the downstream should continue processing with the old configuration

  Scenario: DB connection is lost
    Given the downstream service is running with DB access required
    When the DB connection drops
    Then the downstream should retry for a configured period
    And eventually shutdown gracefully with appropriate logs

  Scenario: Disk full issues
    Given the downstream service is running
    When the disk becomes full
    Then shutdown gracefully with appropriate logs

  Scenario: Unable to read a file in the middle of valid files
    Given the downstream service is processing valid files
    When an unreadable file is encountered
    Then the downstream should log the invalid file
    And continue processing other files
    And move the invalid file to the rejected folder

  Scenario: Unable to read a non-writable file in the middle of valid files
    Given the downstream service is processing valid files
    When a non-writable file is encountered
    Then the downstream should not crash or loop indefinitely
    And it should log the issue and continue with other files

  Scenario: No. of open connections should not increase abnormally
    Given the downstream service is running
    When continuous processing occurs
    Then the number of open connections should remain stable

  Scenario: Not able to connect to external endpoint
    Given the downstream service is processing records for an external endpoint
    When the external endpoint is unreachable
    Then the downstream should skip records for that endpoint
    And continue processing other record types

  Scenario: Configured paths are not present
    Given the configured paths are missing
    When the downstream service starts
    Then the downstream should create the missing directories
    And continue processing normally

  Scenario: External endpoint becomes unavailable in the middle of processing
    Given the downstream service is processing records for an external endpoint
    When the external endpoint goes down mid-processing
    Then the downstream should skip records for that endpoint
    And continue processing other record types

  Scenario: Availability of external endpoint after some time
    Given the downstream service is processing records for an external endpoint
    And the external endpoint is initially down
    When the external endpoint becomes available later
    Then the downstream should resume processing records for that endpoint
