package br.com.authenticator.core.application.usecase;

import br.com.authenticator.core.application.port.inbound.RefreshTokenCommand;
import br.com.authenticator.core.application.port.inbound.TokenResult;
import br.com.authenticator.core.application.port.outbound.RefreshTokenRepository;
import br.com.authenticator.core.application.port.outbound.TokenService;
import br.com.authenticator.core.application.port.outbound.UserRepository;
import br.com.authenticator.core.domain.entity.RefreshToken;
import br.com.authenticator.core.domain.entity.User;
import br.com.authenticator.core.domain.enums.UserStatus;
import br.com.authenticator.core.domain.exceptions.DomainException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;
import static org.mockito.Mockito.lenient;

@ExtendWith(MockitoExtension.class)
class RefreshTokenUseCaseTest {

    @Mock
    RefreshTokenRepository refreshTokenRepository;

    @Mock
    UserRepository userRepository;

    @Mock
    TokenService tokenService;

    private static final long EXPIRATION_MS = 3_600_000L;

    RefreshTokenUseCase useCase;

    @BeforeEach
    void setUp() {
        // hashToken precisa de comportamento real para que os stubs dos testes
        // funcionem corretamente — o helper hashToken() delega ao mock.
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

        useCase = new RefreshTokenUseCase(
                refreshTokenRepository, userRepository, tokenService, EXPIRATION_MS);
    }

    // -------------------------------------------------------------------------
    // Helper factories
    // -------------------------------------------------------------------------

    private String hashToken(String raw) {
        return tokenService.hashToken(raw);
    }

    /** Cria um refresh token válido (ativo, não expirado, não revogado). */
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

    /** Cria um refresh token já expirado. */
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

    /** Cria um refresh token válido e em seguida o revoga. */
    private RefreshToken revokedToken(UUID userId, UUID familyId, String rawToken) {
        RefreshToken token = activeToken(userId, familyId, rawToken);
        token.revoke();
        return token;
    }

    /** Cria um usuário ativo mínimo. */
    private static User activeUser(UUID userId) {
        User user = User.builder()
                .name("Test User")
                .status(UserStatus.ACTIVE)
                .build();
        user.setId(userId);
        user.setCreatedAt(Instant.now());
        user.setUpdatedAt(Instant.now());
        return user;
    }

    /** Cria um usuário inativo. */
    private static User inactiveUser(UUID userId) {
        User user = User.builder()
                .name("Inactive User")
                .status(UserStatus.INACTIVE)
                .build();
        user.setId(userId);
        user.setCreatedAt(Instant.now());
        user.setUpdatedAt(Instant.now());
        return user;
    }

    /** Cria um RefreshToken salvo (com id), simulando o retorno de repository.save(). */
    private static RefreshToken savedToken(RefreshToken proto) {
        RefreshToken saved = RefreshToken.builder()
                .userId(proto.getUserId())
                .familyId(proto.getFamilyId())
                .tokenHash(proto.getTokenHash())
                .expiresAt(proto.getExpiresAt())
                .build();
        saved.setId(UUID.randomUUID());
        saved.setCreatedAt(Instant.now());
        saved.setUpdatedAt(Instant.now());
        return saved;
    }

    // =========================================================================
    // Cenário: renovação bem-sucedida
    // =========================================================================

    @Nested
    class RenovacaoBemSucedida {

        @Test
        void retorna_TokenResult_com_accessToken_e_novo_refreshToken() {
            UUID userId = UUID.randomUUID();
            UUID familyId = UUID.randomUUID();
            String rawToken = "valid-raw-token";

            RefreshToken existing = activeToken(userId, familyId, rawToken);
            User user = activeUser(userId);

            given(refreshTokenRepository.findByTokenHashForUpdate(hashToken(rawToken)))
                    .willReturn(Optional.of(existing));
            given(userRepository.findById(userId))
                    .willReturn(Optional.of(user));
            given(refreshTokenRepository.save(any()))
                    .willAnswer(inv -> savedToken(inv.getArgument(0)));
            given(tokenService.generateAccessToken(user))
                    .willReturn("access-jwt");

            TokenResult result = useCase.execute(new RefreshTokenCommand(rawToken));

            assertThat(result.accessToken()).isEqualTo("access-jwt");
            assertThat(result.refreshToken()).isNotBlank();
        }

        @Test
        void novo_refreshToken_tem_hash_diferente_do_anterior() {
            UUID userId = UUID.randomUUID();
            UUID familyId = UUID.randomUUID();
            String rawToken = "valid-raw-token";

            RefreshToken existing = activeToken(userId, familyId, rawToken);
            User user = activeUser(userId);

            given(refreshTokenRepository.findByTokenHashForUpdate(hashToken(rawToken)))
                    .willReturn(Optional.of(existing));
            given(userRepository.findById(userId))
                    .willReturn(Optional.of(user));
            given(refreshTokenRepository.save(any()))
                    .willAnswer(inv -> savedToken(inv.getArgument(0)));
            given(tokenService.generateAccessToken(user))
                    .willReturn("access-jwt");

            TokenResult result = useCase.execute(new RefreshTokenCommand(rawToken));

            String newHash = hashToken(result.refreshToken());
            assertThat(newHash).isNotEqualTo(hashToken(rawToken));
        }

        @Test
        void novo_refreshToken_e_persistido_antes_do_token_anterior_ser_revogado() {
            UUID userId = UUID.randomUUID();
            UUID familyId = UUID.randomUUID();
            String rawToken = "valid-raw-token";

            RefreshToken existing = activeToken(userId, familyId, rawToken);
            User user = activeUser(userId);

            UUID savedId = UUID.randomUUID();
            given(refreshTokenRepository.findByTokenHashForUpdate(hashToken(rawToken)))
                    .willReturn(Optional.of(existing));
            given(userRepository.findById(userId))
                    .willReturn(Optional.of(user));

            // Primeira chamada a save → retorna o novo token com ID; segunda → retorna o existing revogado
            given(refreshTokenRepository.save(any())).willAnswer(inv -> {
                RefreshToken arg = inv.getArgument(0);
                if (arg.getTokenHash().equals(existing.getTokenHash())) {
                    // É o token antigo sendo revogado
                    return arg;
                }
                // É o novo token sendo persistido
                RefreshToken s = savedToken(arg);
                s.setId(savedId);
                return s;
            });
            given(tokenService.generateAccessToken(user)).willReturn("access-jwt");

            useCase.execute(new RefreshTokenCommand(rawToken));

            // Verifica ordem: primeiro save(newToken), depois save(existing-revogado)
            var inOrder = inOrder(refreshTokenRepository);
            inOrder.verify(refreshTokenRepository).findByTokenHashForUpdate(hashToken(rawToken));
            inOrder.verify(refreshTokenRepository).save(argThat(t -> !t.getTokenHash().equals(existing.getTokenHash())));
            inOrder.verify(refreshTokenRepository).save(argThat(t -> t.getTokenHash().equals(existing.getTokenHash())));
        }

        @Test
        void token_anterior_e_revogado_com_referencia_ao_novo() {
            UUID userId = UUID.randomUUID();
            UUID familyId = UUID.randomUUID();
            String rawToken = "valid-raw-token";

            RefreshToken existing = activeToken(userId, familyId, rawToken);
            User user = activeUser(userId);

            UUID newSavedId = UUID.randomUUID();
            given(refreshTokenRepository.findByTokenHashForUpdate(hashToken(rawToken)))
                    .willReturn(Optional.of(existing));
            given(userRepository.findById(userId))
                    .willReturn(Optional.of(user));
            given(refreshTokenRepository.save(any())).willAnswer(inv -> {
                RefreshToken arg = inv.getArgument(0);
                if (!arg.getTokenHash().equals(existing.getTokenHash())) {
                    RefreshToken s = savedToken(arg);
                    s.setId(newSavedId);
                    return s;
                }
                return arg;
            });
            given(tokenService.generateAccessToken(user)).willReturn("access-jwt");

            useCase.execute(new RefreshTokenCommand(rawToken));

            assertThat(existing.isRevoked()).isTrue();
            assertThat(existing.getReplacedByTokenId()).isEqualTo(newSavedId);
        }

        @Test
        void novo_token_herda_o_mesmo_familyId() {
            UUID userId = UUID.randomUUID();
            UUID familyId = UUID.randomUUID();
            String rawToken = "valid-raw-token";

            RefreshToken existing = activeToken(userId, familyId, rawToken);
            User user = activeUser(userId);

            ArgumentCaptor<RefreshToken> saveCaptor = ArgumentCaptor.forClass(RefreshToken.class);

            given(refreshTokenRepository.findByTokenHashForUpdate(hashToken(rawToken)))
                    .willReturn(Optional.of(existing));
            given(userRepository.findById(userId))
                    .willReturn(Optional.of(user));
            given(refreshTokenRepository.save(saveCaptor.capture()))
                    .willAnswer(inv -> savedToken(inv.getArgument(0)));
            given(tokenService.generateAccessToken(user)).willReturn("access-jwt");

            useCase.execute(new RefreshTokenCommand(rawToken));

            // O primeiro save é o novo token
            RefreshToken newToken = saveCaptor.getAllValues().get(0);
            assertThat(newToken.getFamilyId()).isEqualTo(familyId);
        }

        @Test
        void novo_token_expira_aproximadamente_em_refreshTokenExpirationMs() {
            UUID userId = UUID.randomUUID();
            UUID familyId = UUID.randomUUID();
            String rawToken = "valid-raw-token";

            RefreshToken existing = activeToken(userId, familyId, rawToken);
            User user = activeUser(userId);

            ArgumentCaptor<RefreshToken> saveCaptor = ArgumentCaptor.forClass(RefreshToken.class);

            given(refreshTokenRepository.findByTokenHashForUpdate(hashToken(rawToken)))
                    .willReturn(Optional.of(existing));
            given(userRepository.findById(userId))
                    .willReturn(Optional.of(user));
            given(refreshTokenRepository.save(saveCaptor.capture()))
                    .willAnswer(inv -> savedToken(inv.getArgument(0)));
            given(tokenService.generateAccessToken(user)).willReturn("access-jwt");

            Instant before = Instant.now();
            useCase.execute(new RefreshTokenCommand(rawToken));
            Instant after = Instant.now();

            RefreshToken newToken = saveCaptor.getAllValues().get(0);
            Instant minExpected = before.plusMillis(EXPIRATION_MS);
            Instant maxExpected = after.plusMillis(EXPIRATION_MS);
            assertThat(newToken.getExpiresAt()).isBetween(minExpected, maxExpected);
        }
    }

    // =========================================================================
    // Cenário: token inexistente
    // =========================================================================

    @Nested
    class TokenInexistente {

        @Test
        void lanca_invalidCredentials() {
            given(refreshTokenRepository.findByTokenHashForUpdate(any()))
                    .willReturn(Optional.empty());

            assertThatThrownBy(() -> useCase.execute(new RefreshTokenCommand("ghost-token")))
                    .isInstanceOf(DomainException.class)
                    .satisfies(ex -> {
                        DomainException de = (DomainException) ex;
                        assertThat(de.getCode()).isEqualTo("COD-002");
                        assertThat(de.getStatusCode()).isEqualTo(401);
                    });
        }

        @Test
        void nao_interage_com_userRepository_nem_tokenService() {
            given(refreshTokenRepository.findByTokenHashForUpdate(any()))
                    .willReturn(Optional.empty());

            assertThatThrownBy(() -> useCase.execute(new RefreshTokenCommand("ghost-token")))
                    .isInstanceOf(DomainException.class);

            verifyNoInteractions(userRepository);
            verify(tokenService, never()).generateAccessToken(any());
        }
    }

    // =========================================================================
    // Cenário: token expirado
    // =========================================================================

    @Nested
    class TokenExpirado {

        @Test
        void lanca_invalidCredentials() {
            UUID userId = UUID.randomUUID();
            UUID familyId = UUID.randomUUID();
            String rawToken = "expired-token";

            RefreshToken token = expiredToken(userId, familyId, rawToken);

            given(refreshTokenRepository.findByTokenHashForUpdate(hashToken(rawToken)))
                    .willReturn(Optional.of(token));

            assertThatThrownBy(() -> useCase.execute(new RefreshTokenCommand(rawToken)))
                    .isInstanceOf(DomainException.class)
                    .satisfies(ex -> {
                        DomainException de = (DomainException) ex;
                        assertThat(de.getCode()).isEqualTo("COD-002");
                        assertThat(de.getStatusCode()).isEqualTo(401);
                    });
        }

        @Test
        void nao_persiste_novos_tokens() {
            UUID userId = UUID.randomUUID();
            UUID familyId = UUID.randomUUID();
            String rawToken = "expired-token";

            RefreshToken token = expiredToken(userId, familyId, rawToken);

            given(refreshTokenRepository.findByTokenHashForUpdate(hashToken(rawToken)))
                    .willReturn(Optional.of(token));

            assertThatThrownBy(() -> useCase.execute(new RefreshTokenCommand(rawToken)))
                    .isInstanceOf(DomainException.class);

            verify(refreshTokenRepository, never()).save(any());
            verify(tokenService, never()).generateAccessToken(any());
        }
    }

    // =========================================================================
    // Cenário: token revogado (reutilização detectada)
    // =========================================================================

    @Nested
    class TokenRevogado {

        @Test
        void lanca_refreshTokenReuseDetected() {
            UUID userId = UUID.randomUUID();
            UUID familyId = UUID.randomUUID();
            String rawToken = "revoked-token";

            RefreshToken token = revokedToken(userId, familyId, rawToken);

            given(refreshTokenRepository.findByTokenHashForUpdate(hashToken(rawToken)))
                    .willReturn(Optional.of(token));

            assertThatThrownBy(() -> useCase.execute(new RefreshTokenCommand(rawToken)))
                    .isInstanceOf(DomainException.class)
                    .satisfies(ex -> {
                        DomainException de = (DomainException) ex;
                        assertThat(de.getCode()).isEqualTo("COD-003");
                        assertThat(de.getStatusCode()).isEqualTo(401);
                    });
        }

        @Test
        void revoga_toda_a_familia_antes_de_lancar_excecao() {
            UUID userId = UUID.randomUUID();
            UUID familyId = UUID.randomUUID();
            String rawToken = "revoked-token";

            RefreshToken token = revokedToken(userId, familyId, rawToken);

            given(refreshTokenRepository.findByTokenHashForUpdate(hashToken(rawToken)))
                    .willReturn(Optional.of(token));

            assertThatThrownBy(() -> useCase.execute(new RefreshTokenCommand(rawToken)))
                    .isInstanceOf(DomainException.class);

            var inOrder = inOrder(refreshTokenRepository);
            inOrder.verify(refreshTokenRepository).revokeAllByFamilyId(familyId);
        }

        @Test
        void nao_emite_novos_tokens_nem_acessa_userRepository() {
            UUID userId = UUID.randomUUID();
            UUID familyId = UUID.randomUUID();
            String rawToken = "revoked-token";

            RefreshToken token = revokedToken(userId, familyId, rawToken);

            given(refreshTokenRepository.findByTokenHashForUpdate(hashToken(rawToken)))
                    .willReturn(Optional.of(token));

            assertThatThrownBy(() -> useCase.execute(new RefreshTokenCommand(rawToken)))
                    .isInstanceOf(DomainException.class);

            verifyNoInteractions(userRepository);
            verify(tokenService, never()).generateAccessToken(any());
            verify(refreshTokenRepository, never()).save(any());
        }
    }

    // =========================================================================
    // Cenário: usuário não encontrado
    // =========================================================================

    @Nested
    class UsuarioNaoEncontrado {

        @Test
        void lanca_invalidCredentials() {
            UUID userId = UUID.randomUUID();
            UUID familyId = UUID.randomUUID();
            String rawToken = "valid-raw-token";

            RefreshToken existing = activeToken(userId, familyId, rawToken);

            given(refreshTokenRepository.findByTokenHashForUpdate(hashToken(rawToken)))
                    .willReturn(Optional.of(existing));
            given(userRepository.findById(userId))
                    .willReturn(Optional.empty());

            assertThatThrownBy(() -> useCase.execute(new RefreshTokenCommand(rawToken)))
                    .isInstanceOf(DomainException.class)
                    .satisfies(ex -> {
                        DomainException de = (DomainException) ex;
                        assertThat(de.getCode()).isEqualTo("COD-002");
                        assertThat(de.getStatusCode()).isEqualTo(401);
                    });
        }

        @Test
        void nao_persiste_nem_revoga_tokens() {
            UUID userId = UUID.randomUUID();
            UUID familyId = UUID.randomUUID();
            String rawToken = "valid-raw-token";

            RefreshToken existing = activeToken(userId, familyId, rawToken);

            given(refreshTokenRepository.findByTokenHashForUpdate(hashToken(rawToken)))
                    .willReturn(Optional.of(existing));
            given(userRepository.findById(userId))
                    .willReturn(Optional.empty());

            assertThatThrownBy(() -> useCase.execute(new RefreshTokenCommand(rawToken)))
                    .isInstanceOf(DomainException.class);

            verify(refreshTokenRepository, never()).save(any());
            verify(refreshTokenRepository, never()).revokeAllByFamilyId(any());
            verify(tokenService, never()).generateAccessToken(any());
        }
    }

    // =========================================================================
    // Cenário: usuário inativo
    // =========================================================================

    @Nested
    class UsuarioInativo {

        @Test
        void lanca_invalidCredentials() {
            UUID userId = UUID.randomUUID();
            UUID familyId = UUID.randomUUID();
            String rawToken = "valid-raw-token";

            RefreshToken existing = activeToken(userId, familyId, rawToken);
            User user = inactiveUser(userId);

            given(refreshTokenRepository.findByTokenHashForUpdate(hashToken(rawToken)))
                    .willReturn(Optional.of(existing));
            given(userRepository.findById(userId))
                    .willReturn(Optional.of(user));

            assertThatThrownBy(() -> useCase.execute(new RefreshTokenCommand(rawToken)))
                    .isInstanceOf(DomainException.class)
                    .satisfies(ex -> {
                        DomainException de = (DomainException) ex;
                        assertThat(de.getCode()).isEqualTo("COD-002");
                        assertThat(de.getStatusCode()).isEqualTo(401);
                    });
        }

        @Test
        void nao_persiste_nem_gera_accessToken() {
            UUID userId = UUID.randomUUID();
            UUID familyId = UUID.randomUUID();
            String rawToken = "valid-raw-token";

            RefreshToken existing = activeToken(userId, familyId, rawToken);
            User user = inactiveUser(userId);

            given(refreshTokenRepository.findByTokenHashForUpdate(hashToken(rawToken)))
                    .willReturn(Optional.of(existing));
            given(userRepository.findById(userId))
                    .willReturn(Optional.of(user));

            assertThatThrownBy(() -> useCase.execute(new RefreshTokenCommand(rawToken)))
                    .isInstanceOf(DomainException.class);

            verify(refreshTokenRepository, never()).save(any());
            verify(tokenService, never()).generateAccessToken(any());
        }
    }

    // =========================================================================
    // Cenário: falha na geração do access token
    // =========================================================================

    @Nested
    class FalhaGeracaoAccessToken {

        @Test
        void propaga_excecao_sem_mascarar() {
            UUID userId = UUID.randomUUID();
            UUID familyId = UUID.randomUUID();
            String rawToken = "valid-raw-token";

            RefreshToken existing = activeToken(userId, familyId, rawToken);
            User user = activeUser(userId);

            given(refreshTokenRepository.findByTokenHashForUpdate(hashToken(rawToken)))
                    .willReturn(Optional.of(existing));
            given(userRepository.findById(userId))
                    .willReturn(Optional.of(user));
            given(refreshTokenRepository.save(any()))
                    .willAnswer(inv -> savedToken(inv.getArgument(0)));
            given(tokenService.generateAccessToken(user))
                    .willThrow(new RuntimeException("JWT signing failure"));

            assertThatThrownBy(() -> useCase.execute(new RefreshTokenCommand(rawToken)))
                    .isInstanceOf(RuntimeException.class)
                    .hasMessage("JWT signing failure");
        }
    }

    // =========================================================================
    // Cenário: falha na persistência do novo token
    // =========================================================================

    @Nested
    class FalhaPersistencia {

        @Test
        void propaga_excecao_sem_mascarar() {
            UUID userId = UUID.randomUUID();
            UUID familyId = UUID.randomUUID();
            String rawToken = "valid-raw-token";

            RefreshToken existing = activeToken(userId, familyId, rawToken);
            User user = activeUser(userId);

            given(refreshTokenRepository.findByTokenHashForUpdate(hashToken(rawToken)))
                    .willReturn(Optional.of(existing));
            given(userRepository.findById(userId))
                    .willReturn(Optional.of(user));
            given(refreshTokenRepository.save(any()))
                    .willThrow(new RuntimeException("DB constraint violation"));

            assertThatThrownBy(() -> useCase.execute(new RefreshTokenCommand(rawToken)))
                    .isInstanceOf(RuntimeException.class)
                    .hasMessage("DB constraint violation");
        }

        @Test
        void nao_invoca_tokenService_quando_save_falha() {
            UUID userId = UUID.randomUUID();
            UUID familyId = UUID.randomUUID();
            String rawToken = "valid-raw-token";

            RefreshToken existing = activeToken(userId, familyId, rawToken);
            User user = activeUser(userId);

            given(refreshTokenRepository.findByTokenHashForUpdate(hashToken(rawToken)))
                    .willReturn(Optional.of(existing));
            given(userRepository.findById(userId))
                    .willReturn(Optional.of(user));
            given(refreshTokenRepository.save(any()))
                    .willThrow(new RuntimeException("DB error"));

            assertThatThrownBy(() -> useCase.execute(new RefreshTokenCommand(rawToken)))
                    .isInstanceOf(RuntimeException.class);

            verify(tokenService, never()).generateAccessToken(any());
        }
    }
}
