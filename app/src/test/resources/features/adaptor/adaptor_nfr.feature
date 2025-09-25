@adaptor
Feature: Adaptor & Cabinet NFR

  Scenario: Cabinet not available at start
    Given the cabinet service is not running
    When the adaptor is started with "valid" input
    Then the adaptor should not start

  Scenario: Cabinet shuts down during run
    Given the cabinet service is running
    When the adaptor is started with "valid" input
    And the cabinet shuts down during operation
    Then the adaptor should retry and shutdown gracefully

  Scenario: One Cabinet (HA) instance shuts down
    Given multiple HA cabinet instances are running
    When the adaptor is started with "valid" input
    And one cabinet instance shuts down
    Then the adaptor should continue processing

  Scenario: All Cabinet (HA) instances shut down
    Given multiple HA cabinet instances are running
    When the adaptor is started with "valid" input
    And all cabinet instances shut down
    Then the adaptor should retry and shutdown gracefully

  Scenario: Cabinet accepts but does not respond
    Given cabinet is running and reachable
    When the adaptor is started with "valid" input
    And cabinet accepts request but hangs
    Then the adaptor should retry and shutdown gracefully

  Scenario: A Cabinet (HA) instance hangs
    Given multiple HA cabinet instances are running
    When the adaptor is started with "valid" input
    And one instance accepts request but does not respond
    Then the adaptor should switch to another instance

  Scenario: All Cabinet (HA) instances hang
    Given multiple HA cabinet instances are running
    When the adaptor is started with "valid" input
    And all instances accept request but hang
    Then the adaptor should retry and shutdown gracefully

  # ---------------- File Handling Scenarios ----------------
  Scenario: Valid file is processed
    Given the cabinet service is running
    When the adaptor is started with "valid" input
    Then the adaptor should continue processing

  Scenario Outline: Invalid files are rejected
    Given the cabinet service is running
    When the adaptor is started with "<fileKey>" input
    Then the adaptor should reject the "<fileKey>" file

    Examples:
      | fileKey       |
      | malformed     |
      | unreadable    |
      | nonWritable   |

  Scenario: Bad data arrives via files
    Given the cabinet service is running
    When bad data arrives via files
    Then the adaptor should log the rejected file and continue

  Scenario: Bad data arrives via queues
    Given the cabinet service is running
    When bad data arrives via queues
    Then the adaptor should shutdown gracefully

  # ---------------- Config & Infra NFR Scenarios ----------------
  Scenario: Invalid configuration at startup
    Given the cabinet service is not running
    When the adaptor is started with "invalidConfig" input
    Then the adaptor should not start

  Scenario: Invalid configuration at runtime
    Given the cabinet service is running
    When the adaptor is started with "valid" input
    And invalid configuration is applied dynamically
    Then the adaptor should continue processing

  Scenario: Kafka stream shuts down
    Given cabinet is running and reachable
    When the adaptor is started with "valid" input
    And the stream crashes
    Then the adaptor should retry and shutdown gracefully

  Scenario: DB connection is lost
    Given cabinet is connected to the database
    When the adaptor is started with "valid" input
    And DB connection drops
    Then the adaptor should retry and shutdown gracefully

  Scenario: Disk full condition
    Given cabinet is running and reachable
    When the adaptor is started with "valid" input
    And the disk gets full
    Then the adaptor should shutdown gracefully
