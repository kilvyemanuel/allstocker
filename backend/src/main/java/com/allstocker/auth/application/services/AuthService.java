package com.allstocker.auth.application.services;

import com.allstocker.auth.application.dtos.LoginRequest;
import com.allstocker.auth.application.dtos.Tokens;
import com.allstocker.auth.domain.entities.RefreshToken;
import com.allstocker.auth.domain.entities.Usuario;
import com.allstocker.auth.infrastructure.repositories.RefreshTokenRepository;
import com.allstocker.auth.infrastructure.repositories.UsuarioRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Clock;

@Service
@Transactional
@RequiredArgsConstructor
public class AuthService {
    private final UsuarioRepository usuarioRepository;
    private final RefreshTokenRepository tokenRepository;
    private final TokenService tokenService;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public Tokens login(LoginRequest req) {
        var usuario = usuarioRepository.findByEmail(Usuario.normalizar(req.email()))
                .filter(u -> u.isAtivo() && passwordEncoder.matches(req.senha(), u.getSenhaHash()))
                .orElseThrow(() -> new BadCredentialsException("Email ou senha inválidos"));
        return emitir(usuario);
    }

    public Tokens renovar(String refreshToken) {
        if (refreshToken == null)
            throw new BadCredentialsException("Sessão inválida");

        var atual = tokenRepository.findByTokenHash(tokenService.hash(refreshToken))
                .filter(t -> t.valido(clock.instant()))
                .orElseThrow(() -> new BadCredentialsException("Sessão inválida"));
        atual.revogar();
        return emitir(atual.getUsuario());
    }

    public void sair(String refreshToken) {
        if (refreshToken == null) return;
        tokenRepository.findByTokenHash(tokenService.hash(refreshToken))
                .ifPresent(RefreshToken::revogar);
    }

    private Tokens emitir(Usuario u) {
        return new Tokens(tokenService.gerarAccessToken(u), tokenService.gerarRefreshToken(u));
    }
}
