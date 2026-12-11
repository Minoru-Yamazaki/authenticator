@auth @refresh
Feature: Token Refresh
  As an authenticated user
  I want to refresh my access token using my refresh token
  So that I can continue using the system without logging in again

  Background:
    Given a user is registered with email "refresh-user@example.com" and password "Secret123"
    And I am logged in as "refresh-user@example.com" with password "Secret123"

  Scenario: Successful token refresh
    When I refresh the token
    Then the response status is 200
    And the response contains an access token
    And the response contains a refresh token

  Scenario: Refresh token rotation - old token is revoked
    When I refresh the token
    And I try to refresh using the old refresh token
    Then the response status is 401
    And the response error code is "COD-003"

  Scenario: Refresh with invalid token
    When I refresh using token "invalid-refresh-token-value"
    Then the response status is 401
