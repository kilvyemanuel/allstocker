package com.allstocker.auth.application.services;

import com.allstocker.auth.application.dtos.UsuarioRequest;
import com.allstocker.auth.application.dtos.UsuarioResponse;
import com.allstocker.auth.domain.entities.Usuario;
import com.allstocker.auth.infrastructure.repositories.UsuarioRepository;
import com.allstocker.shared.exception.ConflitoException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UsuarioService {
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public UsuarioResponse criarUsuario(UsuarioRequest req) {
        validarEmailLivre(req.email());

        var usuario = Usuario.criar(req.nome(), req.email(),
                passwordEncoder.encode(req.senha()), req.perfil());

        return UsuarioResponse.de(usuarioRepository.save(usuario));
    }

    private void validarEmailLivre(String email) {
        if (usuarioRepository.existsByEmail(Usuario.normalizar(email)))
            throw new ConflitoException("Email já cadastrado");
    }
}
