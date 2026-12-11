package br.com.authenticator.core.application.port.inbound;

public record TokenResult(
        String accessToken,
        String refreshToken
) {}
