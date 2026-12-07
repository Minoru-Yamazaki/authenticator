package br.com.authenticator.core.application.usecase;

import br.com.authenticator.core.application.port.outbound.UserRepository;
import br.com.authenticator.core.domain.entity.User;
import br.com.authenticator.core.domain.exceptions.DomainException;
import lombok.AllArgsConstructor;

import java.util.UUID;

/**
 * Caso de uso: retorna os dados básicos do usuário autenticado.
 */
@AllArgsConstructor
public class GetCurrentUser {

    private final UserRepository userRepository;

    public User execute(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> DomainException.userNotFound(userId));
    }

}
