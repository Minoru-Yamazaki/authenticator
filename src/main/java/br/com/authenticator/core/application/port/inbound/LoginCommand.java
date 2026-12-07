package br.com.authenticator.core.application.port.inbound;

public record LoginCommand(
        String email,
        String password
) {}
