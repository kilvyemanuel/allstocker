package com.allstocker.auth.application.services;

import com.allstocker.auth.application.dtos.UsuarioRequest;
import com.allstocker.auth.application.dtos.UsuarioUpdateRequest;
import com.allstocker.auth.domain.entities.Usuario;
import com.allstocker.auth.domain.enums.Perfil;
import com.allstocker.auth.infrastructure.repositories.UsuarioRepository;
import com.allstocker.shared.exception.ConflitoException;
import com.allstocker.shared.exception.NaoEncontradoException;
import com.allstocker.shared.exception.RegraDeNegocioException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock UsuarioRepository usuarioRepository;
    @Mock PasswordEncoder passwordEncoder;
    @InjectMocks UsuarioService service;

    private final UUID id = UUID.randomUUID();
    private final UUID outroId = UUID.randomUUID();

    // ---------- criar ----------

    @Test
    void criaComEmailNormalizadoESenhaCodificada() {
        when(passwordEncoder.encode("senha12345")).thenReturn("hash");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));

        var criado = service.criarUsuario(new UsuarioRequest(
                "Ana", " Ana@Teste.com ", "senha12345", Perfil.VENDEDOR));

        assertThat(criado.email()).isEqualTo("ana@teste.com");
        assertThat(criado.perfil()).isEqualTo(Perfil.VENDEDOR);
        assertThat(criado.ativo()).isTrue();
    }

    @Test
    void naoCriaComEmailRepetido() {
        when(usuarioRepository.existsByEmail("ana@teste.com")).thenReturn(true);
        var req = new UsuarioRequest("Ana", "ANA@teste.com", "senha12345", Perfil.CAIXA);

        assertThatThrownBy(() -> service.criarUsuario(req)).isInstanceOf(ConflitoException.class);

        verify(usuarioRepository, never()).save(any());
        verifyNoInteractions(passwordEncoder);
    }

    // ---------- consultar ----------

    @Test
    void listaConvertendoParaResponse() {
        var pageable = PageRequest.of(0, 10);
        when(usuarioRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(ana())));

        var pagina = service.listarUsuarios(pageable);

        assertThat(pagina.getContent()).singleElement()
                .satisfies(u -> assertThat(u.email()).isEqualTo("ana@teste.com"));
    }

    @Test
    void buscarInexistenteFalha() {
        when(usuarioRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.buscarUsuario(id))
                .isInstanceOf(NaoEncontradoException.class);
    }

    // ---------- atualizar ----------

    @Test
    void atualizaOutroUsuario() {
        existe(ana());

        var atualizado = service.atualizarUsuario(id,
                update("Ana Lima", "Ana.Lima@teste.com", Perfil.CAIXA, false), outroId);

        assertThat(atualizado.nome()).isEqualTo("Ana Lima");
        assertThat(atualizado.email()).isEqualTo("ana.lima@teste.com");
        assertThat(atualizado.perfil()).isEqualTo(Perfil.CAIXA);
        assertThat(atualizado.ativo()).isFalse();
    }

    @Test
    void manterOProprioEmailNaoContaComoRepetido() {
        existe(ana());

        service.atualizarUsuario(id, update("Ana", "ANA@teste.com", Perfil.ADMIN, true), outroId);

        verify(usuarioRepository, never()).existsByEmail(anyString());
    }

    @Test
    void naoTrocaParaEmailDeOutroUsuario() {
        existe(ana());
        when(usuarioRepository.existsByEmail("bia@teste.com")).thenReturn(true);
        var req = update("Ana", "bia@teste.com", Perfil.ADMIN, true);

        assertThatThrownBy(() -> service.atualizarUsuario(id, req, outroId))
                .isInstanceOf(ConflitoException.class);
    }

    @Test
    void adminEditaOProprioNome() {
        existe(ana());

        var atualizado = service.atualizarUsuario(id,
                update("Ana Maria", "ana@teste.com", Perfil.ADMIN, true), id);

        assertThat(atualizado.nome()).isEqualTo("Ana Maria");
    }

    @Test
    void adminNaoMudaOProprioPerfil() {
        existe(ana());
        var req = update("Ana", "ana@teste.com", Perfil.CAIXA, true);

        assertThatThrownBy(() -> service.atualizarUsuario(id, req, id))
                .isInstanceOf(RegraDeNegocioException.class);
    }

    @Test
    void adminNaoSeDesativaPelaEdicao() {
        existe(ana());
        var req = update("Ana", "ana@teste.com", Perfil.ADMIN, false);

        assertThatThrownBy(() -> service.atualizarUsuario(id, req, id))
                .isInstanceOf(RegraDeNegocioException.class);
    }

    // ---------- desativar ----------

    @Test
    void desativaOutroUsuario() {
        var usuario = ana();
        existe(usuario);

        service.desativarUsuario(id, outroId);

        assertThat(usuario.isAtivo()).isFalse();
    }

    @Test
    void adminNaoDesativaAPropriaConta() {
        assertThatThrownBy(() -> service.desativarUsuario(id, id))
                .isInstanceOf(RegraDeNegocioException.class);

        verifyNoInteractions(usuarioRepository);
    }

    @Test
    void desativarInexistenteFalha() {
        when(usuarioRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.desativarUsuario(id, outroId))
                .isInstanceOf(NaoEncontradoException.class);
    }

    // ---------- apoio ----------

    private Usuario ana() {
        return Usuario.criar("Ana", "ana@teste.com", "hash", Perfil.ADMIN);
    }

    private void existe(Usuario usuario) {
        when(usuarioRepository.findById(id)).thenReturn(Optional.of(usuario));
    }

    private UsuarioUpdateRequest update(String nome, String email, Perfil perfil, boolean ativo) {
        return new UsuarioUpdateRequest(nome, email, perfil, ativo);
    }
}
