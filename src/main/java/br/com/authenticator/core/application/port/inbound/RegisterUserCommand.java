package br.com.authenticator.core.application.port.inbound;

public record RegisterUserCommand(
        String name,
        String email,
        String password
) {}
