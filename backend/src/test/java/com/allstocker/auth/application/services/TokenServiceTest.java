package com.allstocker.auth.application.services;

import com.allstocker.auth.domain.entities.RefreshToken;
import com.allstocker.auth.domain.entities.Usuario;
import com.allstocker.auth.domain.enums.Perfil;
import com.allstocker.auth.infrastructure.repositories.RefreshTokenRepository;
import com.allstocker.shared.config.AppProperties;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class TokenServiceTest {

    private final SecretKey chave = new SecretKeySpec(
            "chave-exclusiva-de-teste-com-mais-de-32-bytes".getBytes(StandardCharsets.UTF_8),
            "HmacSHA256");
    // Precisa ser "agora": o decoder valida a expiração pelo relógio do sistema.
    private final Instant agora = Instant.now().truncatedTo(ChronoUnit.SECONDS);
    private final RefreshTokenRepository repository = mock(RefreshTokenRepository.class);

    private TokenService service;
    private Usuario usuario;

    @BeforeEach
    void preparar() {
        var propriedades = new AppProperties(
                new AppProperties.Jwt(Duration.ofMinutes(15), Duration.ofDays(7)),
                new AppProperties.Venda(BigDecimal.TEN));
        service = new TokenService(new NimbusJwtEncoder(new ImmutableSecret<>(chave)),
                repository, propriedades, Clock.fixed(agora, ZoneOffset.UTC));

        usuario = Usuario.criar("Maria", "maria@teste.com", "hash", Perfil.CAIXA);
        ReflectionTestUtils.setField(usuario, "id", UUID.randomUUID());
    }

    @Test
    void accessTokenTemSujeitoPerfilEValidadeDe15Minutos() {
        var decoder = NimbusJwtDecoder.withSecretKey(chave).macAlgorithm(MacAlgorithm.HS256).build();

        var jwt = decoder.decode(service.gerarAccessToken(usuario));

        assertThat(jwt.getSubject()).isEqualTo(usuario.getId().toString());
        assertThat(jwt.getClaimAsString("perfil")).isEqualTo("CAIXA");
        assertThat(jwt.getIssuedAt()).isEqualTo(agora);
        assertThat(jwt.getExpiresAt()).isEqualTo(agora.plus(Duration.ofMinutes(15)));
    }

    @Test
    void refreshTokenEGravadoSomenteComoHash() {
        var token = service.gerarRefreshToken(usuario);

        var salvo = ArgumentCaptor.forClass(RefreshToken.class);
        verify(repository).save(salvo.capture());
        assertThat(salvo.getValue().getTokenHash())
                .isEqualTo(service.hash(token))
                .isNotEqualTo(token)
                .hasSize(64);
        assertThat(salvo.getValue().getExpiraEm()).isEqualTo(agora.plus(Duration.ofDays(7)));
        assertThat(salvo.getValue().getUsuario()).isEqualTo(usuario);
    }

    @Test
    void cadaRefreshTokenEDiferente() {
        assertThat(service.gerarRefreshToken(usuario))
                .isNotEqualTo(service.gerarRefreshToken(usuario));
    }
}
