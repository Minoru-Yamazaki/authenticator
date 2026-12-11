@user @me
Feature: Get Current User
  As an authenticated user
  I want to retrieve my own profile
  So that I can see my account details

  Background:
    Given a user is registered with email "me-user@example.com" and password "Secret123"
    And I am logged in as "me-user@example.com" with password "Secret123"

  Scenario: Get own profile with valid token
    When I request my profile
    Then the response status is 200
    And the response contains a user with email "me-user@example.com"

  Scenario: Get own profile without token
    When I request my profile without authentication
    Then the response status is 401

  Scenario: Get own profile with expired or invalid token
    When I request my profile with token "Bearer invalid.jwt.token"
    Then the response status is 401
