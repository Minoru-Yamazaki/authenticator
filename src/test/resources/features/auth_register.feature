@auth @register
Feature: User Registration
  As a new user
  I want to register an account
  So that I can authenticate in the system

  Scenario: Successful registration
    When I register with name "Alice Test", email "alice@example.com" and password "Secret123"
    Then the response status is 201
    And the response contains a user with email "alice@example.com" and name "Alice Test"
    And the user has role "USER"

  Scenario: Registration with duplicate email
    Given a user is registered with email "bob@example.com" and password "Secret123"
    When I register with name "Bob Again", email "bob@example.com" and password "Secret123"
    Then the response status is 409
    And the response error code is "COD-005"

  Scenario: Registration with weak password - no uppercase
    When I register with name "Charlie Test", email "charlie@example.com" and password "secret123"
    Then the response status is 422

  Scenario: Registration with password shorter than 8 characters
    When I register with name "Dave Test", email "dave@example.com" and password "Ab1"
    Then the response status is 422

  Scenario: Registration with invalid email format
    When I register with name "Eve Test", email "not-an-email" and password "Secret123"
    Then the response status is 422
