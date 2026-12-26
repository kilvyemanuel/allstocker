package com.allstocker.auth.application.services;

import com.allstocker.auth.application.dtos.UsuarioRequest;
import com.allstocker.auth.application.dtos.UsuarioResponse;
import com.allstocker.auth.application.dtos.UsuarioUpdateRequest;
import com.allstocker.auth.domain.entities.Usuario;
import com.allstocker.auth.infrastructure.repositories.UsuarioRepository;
import com.allstocker.shared.exception.ConflitoException;
import com.allstocker.shared.exception.NaoEncontradoException;
import com.allstocker.shared.exception.RegraDeNegocioException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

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

    @Transactional(readOnly = true)
    public Page<UsuarioResponse> listarUsuarios(Pageable pageable) {
        return usuarioRepository.findAll(pageable).map(UsuarioResponse::de);
    }

    @Transactional(readOnly = true)
    public UsuarioResponse buscarUsuario(UUID id) {
        return UsuarioResponse.de(obterUsuario(id));
    }

    @Transactional
    public UsuarioResponse atualizarUsuario(UUID id, UsuarioUpdateRequest req, UUID adminId) {
        var usuario = obterUsuario(id);
        if (id.equals(adminId) && (req.perfil() != usuario.getPerfil() || !req.ativo()))
            throw new RegraDeNegocioException("Você não pode alterar o próprio perfil nem se desativar");

        if (!usuario.getEmail().equals(Usuario.normalizar(req.email())))
            validarEmailLivre(req.email());

        usuario.atualizar(req.nome(), req.email(), req.perfil(), req.ativo());
        return UsuarioResponse.de(usuario);
    }

    @Transactional
    public void desativarUsuario(UUID id, UUID adminId) {
        if (id.equals(adminId))
            throw new RegraDeNegocioException("Você não pode desativar a própria conta");

        obterUsuario(id).desativar();
    }

    public Usuario obterUsuario(UUID id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new NaoEncontradoException("Usuário não encontrado"));
    }

    private void validarEmailLivre(String email) {
        if (usuarioRepository.existsByEmail(Usuario.normalizar(email)))
            throw new ConflitoException("Email já cadastrado");
    }
}
