@upstream
Feature: Upstream Service Non-Functional Requirements

  Background:
    Given upstream service is running with valid configuration
    And database service is available
    And mock-server is available for external endpoint simulation

  @error_handling @smoke
  Scenario: Handle invalid null request
    When I send a null request
    Then the system should log "Error while handling: null"
    And the system should throw NullPointerException
    And continue processing next valid requests

  @error_handling
  Scenario: Reject huge payload requests
    When I send a request with payload size exceeding limit
    Then the system should log "Payload size exceeds limit"
    And continue processing next valid requests

  @endpoint_failure @smoke
  Scenario: Handle internal endpoint unavailability
    Given the internal endpoint "in-stub" is not available
    When I send a valid request
    Then the system should return "503 Service Unavailable" response
    And log "Internal endpoint unavailable"

  @endpoint_failure
  Scenario: Handle external endpoint unavailability
    Given the external endpoint "crm-stub" is not available
    When I send a valid request
    Then the system should return "503 Service Unavailable" response
    And log "CRM endpoint unavailable"
    And specify which endpoint has the problem

  @response_validation
  Scenario: Handle unexpected internal response format
    Given the internal endpoint returns malformed response
    When I send a valid request
    Then the system should reject the request
    And log "Invalid response format from internal endpoint"

  @response_validation
  Scenario: Handle unexpected external response format
    Given the external endpoint returns malformed response
    When I send a valid request
    Then the system should reject the request
    And log "Invalid response format from CRM endpoint"

  @response_validation
  Scenario: Handle oversized response from endpoints
    Given an endpoint returns response exceeding size limit
    When I send a valid request
    Then the system should reject the request
    And log "Response size exceeds limit"

  @database @smoke
  Scenario: Handle database connection failure during cache initialization
    Given database is unavailable during startup
    When upstream service starts
    Then it should retry connection 3 times
    And shutdown gracefully if connection fails
    And log "database connection retries exhausted"

  @database
  Scenario: Handle database connection failure during transaction
    Given database becomes unavailable during operation
    When processing a transaction
    Then it should retry connection 3 times
    And shutdown gracefully if connection fails
    And log "initiating graceful shutdown"

  @configuration @smoke
  Scenario: Handle invalid configuration at startup
    Given configuration file has missing required fields
    When upstream service starts
    Then it should not start
    And display descriptive error about missing fields

  @configuration
  Scenario: Handle invalid configuration update at runtime
    Given an invalid configuration update is received
    When processing the update
    Then it should fallback to previous valid configuration
    And continue processing
    And log "reverting to previous configuration"

  @connection_management
  Scenario: Maintain stable connection pool under load
    When processing 100 consecutive requests
    Then the number of open connections should not increase continuously
    And should remain below 20 connections

  @resource_management
  Scenario: Handle missing configured paths
    Given required directories do not exist
    When upstream service starts
    Then it should create missing directories
    And continue processing
    And log "created missing directory"

  @disk_failure @smoke
  Scenario: Handle disk full for debug records
    Given disk is full
    When writing debug record
    Then it should log "No space left on device"
    And continue processing
    And skip the debug record

  @disk_failure
  Scenario: Handle disk full for reward records
    Given disk is full
    When writing reward record
    Then it should log "No space left on device"
    And initiate graceful shutdown
    And log "initiating shutdown due to disk full"

  @recovery @smoke
  Scenario: Recover after endpoint becomes available
    Given endpoint was unavailable
    And later becomes available
    When sending requests during downtime
    Then it should reject requests with "503 Service Unavailable"
    And and when endpoint is available It should process new requests normally

  @external_system
  Scenario: Handle external system unavailability
    Given external system is not responding
    When sending requests
    Then it should log "Connection refused"
    And continue processing next requests