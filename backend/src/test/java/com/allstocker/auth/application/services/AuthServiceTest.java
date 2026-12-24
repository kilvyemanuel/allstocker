package com.allstocker.auth.application.services;

import com.allstocker.auth.application.dtos.LoginRequest;
import com.allstocker.auth.application.dtos.Tokens;
import com.allstocker.auth.domain.entities.RefreshToken;
import com.allstocker.auth.domain.entities.Usuario;
import com.allstocker.auth.domain.enums.Perfil;
import com.allstocker.auth.infrastructure.repositories.RefreshTokenRepository;
import com.allstocker.auth.infrastructure.repositories.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final Instant AGORA = Instant.parse("2026-12-24T12:00:00Z");

    @Mock UsuarioRepository usuarioRepository;
    @Mock RefreshTokenRepository tokenRepository;
    @Mock TokenService tokenService;
    @Mock PasswordEncoder passwordEncoder;

    private AuthService service;
    private Usuario usuario;

    @BeforeEach
    void preparar() {
        service = new AuthService(usuarioRepository, tokenRepository, tokenService,
                passwordEncoder, Clock.fixed(AGORA, ZoneOffset.UTC));
        usuario = Usuario.criar("Maria", "maria@teste.com", "hash", Perfil.VENDEDOR);
    }

    @Test
    void loginNormalizaOEmailEEmiteOsTokens() {
        when(usuarioRepository.findByEmail("maria@teste.com")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("senha123", "hash")).thenReturn(true);
        prepararEmissao();

        var tokens = service.login(new LoginRequest("  MARIA@Teste.com ", "senha123"));

        assertThat(tokens).isEqualTo(new Tokens("access", "novo-refresh"));
    }

    @Test
    void loginComEmailDesconhecidoFalha() {
        when(usuarioRepository.findByEmail("x@teste.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.login(new LoginRequest("x@teste.com", "senha123")))
                .isInstanceOf(BadCredentialsException.class);
        verifyNoInteractions(tokenService);
    }

    @Test
    void loginComSenhaErradaFalha() {
        when(usuarioRepository.findByEmail("maria@teste.com")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("errada", "hash")).thenReturn(false);

        assertThatThrownBy(() -> service.login(new LoginRequest("maria@teste.com", "errada")))
                .isInstanceOf(BadCredentialsException.class);
        verifyNoInteractions(tokenService);
    }

    @Test
    void loginDeUsuarioInativoFalha() {
        desativar();
        when(usuarioRepository.findByEmail("maria@teste.com")).thenReturn(Optional.of(usuario));

        assertThatThrownBy(() -> service.login(new LoginRequest("maria@teste.com", "senha123")))
                .isInstanceOf(BadCredentialsException.class);
        verifyNoInteractions(tokenService);
    }

    @Test
    void renovarRevogaOAntigoEEmiteNovos() {
        var atual = tokenQueExpiraEm(AGORA.plus(Duration.ofDays(1)));
        prepararBusca(atual);
        prepararEmissao();

        var tokens = service.renovar("antigo");

        assertThat(atual.isRevogado()).isTrue();
        assertThat(tokens.refreshToken()).isEqualTo("novo-refresh");
    }

    @Test
    void renovarSemTokenFalha() {
        assertThatThrownBy(() -> service.renovar(null))
                .isInstanceOf(BadCredentialsException.class);
        verifyNoInteractions(tokenRepository, tokenService);
    }

    @Test
    void renovarComTokenDesconhecidoFalha() {
        when(tokenService.hash("antigo")).thenReturn("hash-antigo");
        when(tokenRepository.findByTokenHash("hash-antigo")).thenReturn(Optional.empty());

        assertRenovacaoRecusada();
    }

    @Test
    void renovarComTokenRevogadoFalha() {
        var atual = tokenQueExpiraEm(AGORA.plus(Duration.ofDays(1)));
        atual.revogar();
        prepararBusca(atual);

        assertRenovacaoRecusada();
    }

    @Test
    void renovarNoInstanteExatoDaExpiracaoFalha() {
        prepararBusca(tokenQueExpiraEm(AGORA));

        assertRenovacaoRecusada();
    }

    @Test
    void renovarDeUsuarioInativoFalha() {
        desativar();
        prepararBusca(tokenQueExpiraEm(AGORA.plus(Duration.ofDays(1))));

        assertRenovacaoRecusada();
    }

    @Test
    void sairRevogaOToken() {
        var atual = tokenQueExpiraEm(AGORA.plus(Duration.ofDays(1)));
        prepararBusca(atual);

        service.sair("antigo");

        assertThat(atual.isRevogado()).isTrue();
    }

    @Test
    void sairSemTokenNaoFazNada() {
        service.sair(null);

        verifyNoInteractions(tokenRepository, tokenService);
    }

    private void assertRenovacaoRecusada() {
        assertThatThrownBy(() -> service.renovar("antigo"))
                .isInstanceOf(BadCredentialsException.class);
        verify(tokenService, never()).gerarAccessToken(any());
        verify(tokenService, never()).gerarRefreshToken(any());
    }

    private void prepararBusca(RefreshToken token) {
        when(tokenService.hash("antigo")).thenReturn("hash-antigo");
        when(tokenRepository.findByTokenHash("hash-antigo")).thenReturn(Optional.of(token));
    }

    private void prepararEmissao() {
        when(tokenService.gerarAccessToken(usuario)).thenReturn("access");
        when(tokenService.gerarRefreshToken(usuario)).thenReturn("novo-refresh");
    }

    private RefreshToken tokenQueExpiraEm(Instant expiraEm) {
        return RefreshToken.criar(usuario, "hash-antigo", AGORA.minus(Duration.ofDays(1)), expiraEm);
    }

    private void desativar() {
        ReflectionTestUtils.setField(usuario, "ativo", false);
    }
}
