@auth @logout
Feature: Logout
  As an authenticated user
  I want to log out
  So that my refresh token is revoked

  Background:
    Given a user is registered with email "logout-user@example.com" and password "Secret123"
    And I am logged in as "logout-user@example.com" with password "Secret123"

  Scenario: Successful logout
    When I log out
    Then the response status is 204

  Scenario: Logout is idempotent - logging out twice returns no error
    When I log out
    And I log out
    Then the response status is 204

  Scenario: Refresh token is unusable after logout
    When I log out
    And I refresh the token
    Then the response status is 401
