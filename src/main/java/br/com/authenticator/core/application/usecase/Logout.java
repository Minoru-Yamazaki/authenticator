package br.com.authenticator.core.application.usecase;

import br.com.authenticator.core.application.port.inbound.LogoutCommand;
import br.com.authenticator.core.application.port.outbound.RefreshTokenRepository;
import br.com.authenticator.core.application.port.outbound.TokenService;
import lombok.AllArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

/**
 * Caso de uso: logout — revoga toda a família do refresh token apresentado.
 *
 * Revogar a família inteira garante que tokens anteriores da mesma cadeia de
 * rotação que possam ter vazado também sejam invalidados, não apenas o token
 * atual. Sem isso, um atacante com um token mais antigo da família continuaria
 * com acesso válido mesmo após o usuário fazer logout.
 *
 * É idempotente: tokens inexistentes ou de família já revogada não geram erro.
 */
@AllArgsConstructor
public class Logout {

    private final RefreshTokenRepository refreshTokenRepository;
    private final TokenService tokenService;

    @Transactional
    public void execute(LogoutCommand command) {
        String tokenHash = tokenService.hashToken(command.refreshToken());

        refreshTokenRepository.findByTokenHash(tokenHash)
                .ifPresent(token -> refreshTokenRepository.revokeAllByFamilyId(token.getFamilyId()));
    }

}
