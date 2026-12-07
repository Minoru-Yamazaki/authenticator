package br.com.authenticator.core.application.port.inbound;

public record LogoutCommand(String refreshToken) {}
