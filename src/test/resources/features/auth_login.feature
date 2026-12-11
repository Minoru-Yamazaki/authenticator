@auth @login
Feature: User Login
  As a registered user
  I want to log in with my credentials
  So that I receive access and refresh tokens

  Background:
    Given a user is registered with email "login-user@example.com" and password "Secret123"

  Scenario: Successful login
    When I log in with email "login-user@example.com" and password "Secret123"
    Then the response status is 200
    And the response contains an access token
    And the response contains a refresh token

  Scenario: Login with wrong password
    When I log in with email "login-user@example.com" and password "WrongPassword1"
    Then the response status is 401
    And the response error code is "COD-002"

  Scenario: Login with non-existent email
    When I log in with email "ghost@example.com" and password "Secret123"
    Then the response status is 401
    And the response error code is "COD-002"
