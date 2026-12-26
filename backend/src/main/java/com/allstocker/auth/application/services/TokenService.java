package com.allstocker.auth.application.services;

import com.allstocker.auth.domain.entities.RefreshToken;
import com.allstocker.auth.domain.entities.Usuario;
import com.allstocker.auth.infrastructure.repositories.RefreshTokenRepository;
import com.allstocker.shared.config.AppProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.Base64;
import java.util.HexFormat;

@Service
@RequiredArgsConstructor
public class TokenService {
    private final JwtEncoder jwtEncoder;
    private final RefreshTokenRepository refreshTokenRepository;
    private final AppProperties appProperties;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    public String gerarAccessToken(Usuario u) {
        var agora = clock.instant();
        var claims = JwtClaimsSet.builder()
                .subject(u.getId().toString())
                .claim("perfil", u.getPerfil().name())
                .issuedAt(agora)
                .expiresAt(agora.plus(appProperties.accessTtl()))
                .build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    public String gerarRefreshToken(Usuario u) {
        var bytes = new byte[32];
        random.nextBytes(bytes);
        var token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        var agora = clock.instant();
        var refreshToken = RefreshToken.criar(u, hash(token), agora, agora.plus(appProperties.refreshTtl()));
        refreshTokenRepository.save(refreshToken);
        return token;
    }

    String hash(String token) {
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
