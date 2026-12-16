package br.com.authenticator.core.application.port.outbound;

import br.com.authenticator.core.domain.entity.User;

/**
 * Porta de saída para geração, validação e hashing de tokens.
 */
public interface TokenService {

    /** Gera um Access Token JWT assinado com RS256 para o usuário. */
    String generateAccessToken(User user);

    /** Extrai o subject (userId) de um token válido. Lança exceção se inválido ou expirado. */
    String extractSubject(String token);

    /** Valida assinatura, emissor, audiência e expiração. */
    boolean isValid(String token);

    /** Produz um hash unidirecional do refresh token raw para armazenamento seguro. */
    String hashToken(String raw);

}
