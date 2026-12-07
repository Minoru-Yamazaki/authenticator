package br.com.authenticator.inbound.dto.response;

import br.com.authenticator.core.domain.enums.Role;

import java.util.Set;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String name,
        String email,
        Set<Role> roles
) {}

