package br.com.authenticator.core.application.usecase;

import br.com.authenticator.core.application.port.inbound.LogoutCommand;
import br.com.authenticator.core.application.port.outbound.RefreshTokenRepository;
import br.com.authenticator.core.application.port.outbound.TokenService;
import br.com.authenticator.core.domain.entity.RefreshToken;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LogoutTest {

    @Mock
    RefreshTokenRepository refreshTokenRepository;

    @Mock
    TokenService tokenService;

    Logout useCase;

    @BeforeEach
    void setUp() {
        lenient().when(tokenService.hashToken(any())).thenAnswer(inv -> {
            String raw = inv.getArgument(0);
            try {
                var digest = java.security.MessageDigest.getInstance("SHA-256");
                byte[] hash = digest.digest(raw.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                return java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
            } catch (java.security.NoSuchAlgorithmException e) {
                throw new IllegalStateException("SHA-256 not available", e);
            }
        });

        useCase = new Logout(refreshTokenRepository, tokenService);
    }

    // -------------------------------------------------------------------------
    // Helper factories
    // -------------------------------------------------------------------------

    private String hashToken(String raw) {
        return tokenService.hashToken(raw);
    }

    private RefreshToken activeToken(UUID userId, UUID familyId, String rawToken) {
        RefreshToken token = RefreshToken.builder()
                .userId(userId)
                .familyId(familyId)
                .tokenHash(hashToken(rawToken))
                .expiresAt(Instant.now().plusSeconds(3600))
                .build();
        token.setId(UUID.randomUUID());
        token.setCreatedAt(Instant.now());
        token.setUpdatedAt(Instant.now());
        return token;
    }

    private RefreshToken expiredToken(UUID userId, UUID familyId, String rawToken) {
        RefreshToken token = RefreshToken.builder()
                .userId(userId)
                .familyId(familyId)
                .tokenHash(hashToken(rawToken))
                .expiresAt(Instant.now().minusSeconds(1))
                .build();
        token.setId(UUID.randomUUID());
        token.setCreatedAt(Instant.now());
        token.setUpdatedAt(Instant.now());
        return token;
    }

    private RefreshToken revokedToken(UUID userId, UUID familyId, String rawToken) {
        RefreshToken token = activeToken(userId, familyId, rawToken);
        token.revoke();
        return token;
    }

    // =========================================================================
    // Cenário: token válido encontrado
    // =========================================================================

    @Nested
    class TokenValido {

        @Test
        void revoga_toda_a_familia_do_token_apresentado() {
            UUID userId = UUID.randomUUID();
            UUID familyId = UUID.randomUUID();
            String rawToken = "valid-raw-token";

            RefreshToken token = activeToken(userId, familyId, rawToken);

            given(refreshTokenRepository.findByTokenHash(hashToken(rawToken)))
                    .willReturn(Optional.of(token));

            useCase.execute(new LogoutCommand(rawToken));

            verify(refreshTokenRepository).revokeAllByFamilyId(familyId);
        }

        @Test
        void passa_o_hash_correto_para_findByTokenHash() {
            String rawToken = "valid-raw-token";
            UUID familyId = UUID.randomUUID();

            RefreshToken token = activeToken(UUID.randomUUID(), familyId, rawToken);
            String expectedHash = hashToken(rawToken);

            given(refreshTokenRepository.findByTokenHash(expectedHash))
                    .willReturn(Optional.of(token));

            useCase.execute(new LogoutCommand(rawToken));

            verify(refreshTokenRepository).findByTokenHash(expectedHash);
        }

        @Test
        void nao_usa_findByTokenHashForUpdate() {
            String rawToken = "valid-raw-token";
            UUID familyId = UUID.randomUUID();

            RefreshToken token = activeToken(UUID.randomUUID(), familyId, rawToken);

            given(refreshTokenRepository.findByTokenHash(hashToken(rawToken)))
                    .willReturn(Optional.of(token));

            useCase.execute(new LogoutCommand(rawToken));

            verify(refreshTokenRepository, never()).findByTokenHashForUpdate(any());
        }

        @Test
        void nao_lanca_excecao() {
            UUID familyId = UUID.randomUUID();
            String rawToken = "valid-raw-token";

            RefreshToken token = activeToken(UUID.randomUUID(), familyId, rawToken);

            given(refreshTokenRepository.findByTokenHash(hashToken(rawToken)))
                    .willReturn(Optional.of(token));

            assertThatCode(() -> useCase.execute(new LogoutCommand(rawToken)))
                    .doesNotThrowAnyException();
        }
    }

    // =========================================================================
    // Cenário: token inexistente (idempotência)
    // =========================================================================

    @Nested
    class TokenInexistente {

        @Test
        void nao_revoga_nenhuma_familia() {
            given(refreshTokenRepository.findByTokenHash(any()))
                    .willReturn(Optional.empty());

            useCase.execute(new LogoutCommand("ghost-token"));

            verify(refreshTokenRepository, never()).revokeAllByFamilyId(any());
        }

        @Test
        void nao_lanca_excecao() {
            given(refreshTokenRepository.findByTokenHash(any()))
                    .willReturn(Optional.empty());

            assertThatCode(() -> useCase.execute(new LogoutCommand("ghost-token")))
                    .doesNotThrowAnyException();
        }

        @Test
        void nao_realiza_operacoes_adicionais_no_repositorio() {
            given(refreshTokenRepository.findByTokenHash(any()))
                    .willReturn(Optional.empty());

            useCase.execute(new LogoutCommand("ghost-token"));

            verify(refreshTokenRepository).findByTokenHash(any());
            verifyNoMoreInteractions(refreshTokenRepository);
        }
    }

    // =========================================================================
    // Cenário: token já revogado (idempotência — reutilização após logout)
    // =========================================================================

    @Nested
    class TokenJaRevogado {

        @Test
        void ainda_revoga_a_familia_pois_token_esta_presente_no_repositorio() {
            UUID userId = UUID.randomUUID();
            UUID familyId = UUID.randomUUID();
            String rawToken = "revoked-token";

            RefreshToken token = revokedToken(userId, familyId, rawToken);

            given(refreshTokenRepository.findByTokenHash(hashToken(rawToken)))
                    .willReturn(Optional.of(token));

            useCase.execute(new LogoutCommand(rawToken));

            verify(refreshTokenRepository).revokeAllByFamilyId(familyId);
        }

        @Test
        void nao_lanca_excecao() {
            UUID userId = UUID.randomUUID();
            UUID familyId = UUID.randomUUID();
            String rawToken = "revoked-token";

            RefreshToken token = revokedToken(userId, familyId, rawToken);

            given(refreshTokenRepository.findByTokenHash(hashToken(rawToken)))
                    .willReturn(Optional.of(token));

            assertThatCode(() -> useCase.execute(new LogoutCommand(rawToken)))
                    .doesNotThrowAnyException();
        }
    }

    // =========================================================================
    // Cenário: token expirado presente no repositório (idempotência)
    // =========================================================================

    @Nested
    class TokenExpirado {

        @Test
        void ainda_revoga_a_familia_pois_token_esta_presente_no_repositorio() {
            UUID userId = UUID.randomUUID();
            UUID familyId = UUID.randomUUID();
            String rawToken = "expired-token";

            RefreshToken token = expiredToken(userId, familyId, rawToken);

            given(refreshTokenRepository.findByTokenHash(hashToken(rawToken)))
                    .willReturn(Optional.of(token));

            useCase.execute(new LogoutCommand(rawToken));

            verify(refreshTokenRepository).revokeAllByFamilyId(familyId);
        }

        @Test
        void nao_lanca_excecao() {
            UUID userId = UUID.randomUUID();
            UUID familyId = UUID.randomUUID();
            String rawToken = "expired-token";

            RefreshToken token = expiredToken(userId, familyId, rawToken);

            given(refreshTokenRepository.findByTokenHash(hashToken(rawToken)))
                    .willReturn(Optional.of(token));

            assertThatCode(() -> useCase.execute(new LogoutCommand(rawToken)))
                    .doesNotThrowAnyException();
        }
    }

    // =========================================================================
    // Cenário: hashing e delegação ao TokenService
    // =========================================================================

    @Nested
    class HashingDoToken {

        @Test
        void delega_o_hash_ao_tokenService() {
            String rawToken = "raw-token-value";

            given(refreshTokenRepository.findByTokenHash(any()))
                    .willReturn(Optional.empty());

            useCase.execute(new LogoutCommand(rawToken));

            verify(tokenService).hashToken(rawToken);
        }

        @Test
        void tokens_diferentes_nao_colidem_em_findByTokenHash() {
            String tokenA = "token-alpha";
            String tokenB = "token-beta";

            RefreshToken token = activeToken(UUID.randomUUID(), UUID.randomUUID(), tokenA);

            given(refreshTokenRepository.findByTokenHash(hashToken(tokenA)))
                    .willReturn(Optional.of(token));
            given(refreshTokenRepository.findByTokenHash(hashToken(tokenB)))
                    .willReturn(Optional.empty());

            useCase.execute(new LogoutCommand(tokenA));
            verify(refreshTokenRepository).revokeAllByFamilyId(token.getFamilyId());

            clearInvocations(refreshTokenRepository);

            useCase.execute(new LogoutCommand(tokenB));
            verify(refreshTokenRepository, never()).revokeAllByFamilyId(any());
        }
    }
}
