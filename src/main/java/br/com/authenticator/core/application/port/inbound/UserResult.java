package br.com.authenticator.core.application.port.inbound;

import br.com.authenticator.core.domain.enums.Role;

import java.util.Set;
import java.util.UUID;

public record UserResult(
        UUID id,
        String name,
        String email,
        Set<Role> roles
) {}
