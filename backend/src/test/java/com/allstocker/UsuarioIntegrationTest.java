package com.allstocker;

import com.allstocker.auth.domain.entities.Usuario;
import com.allstocker.auth.domain.enums.Perfil;
import com.allstocker.auth.infrastructure.repositories.RefreshTokenRepository;
import com.allstocker.auth.infrastructure.repositories.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class UsuarioIntegrationTest {

    @Autowired WebApplicationContext context;
    @Autowired UsuarioRepository usuarioRepository;
    @Autowired RefreshTokenRepository tokenRepository;

    private MockMvc mvc;
    private Usuario admin;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        // Só apaga o banco descartável do Testcontainers.
        tokenRepository.deleteAll();
        usuarioRepository.deleteAll();
        admin = salvar("Zeca", "admin@teste.com", Perfil.ADMIN);
    }

    // ---------- permissões ----------

    @Test
    void semTokenRetorna401() throws Exception {
        mvc.perform(get("/usuarios")).andExpect(status().isUnauthorized());
    }

    @Test
    void quemNaoEAdminRetorna403() throws Exception {
        mvc.perform(get("/usuarios").with(como(admin.getId(), "VENDEDOR")))
                .andExpect(status().isForbidden());
    }

    @Test
    void qualquerLogadoConsultaOsPropriosDados() throws Exception {
        var ana = salvar("Ana", "ana@teste.com", Perfil.VENDEDOR);

        mvc.perform(get("/usuarios/me").with(como(ana.getId(), "VENDEDOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ana@teste.com"))
                .andExpect(jsonPath("$.senhaHash").doesNotExist());
    }

    // ---------- endpoints ----------

    @Test
    void criaERecusaEmailRepetido() throws Exception {
        var requisicao = post("/usuarios").with(comoAdmin())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"nome":"Ana","email":"Ana@Teste.com","senha":"senha12345","perfil":"VENDEDOR"}
                        """);

        mvc.perform(requisicao)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("ana@teste.com"))
                .andExpect(jsonPath("$.senha").doesNotExist());
        mvc.perform(requisicao).andExpect(status().isConflict());
    }

    @Test
    void criarComDadosInvalidosRetorna400() throws Exception {
        mvc.perform(post("/usuarios").with(comoAdmin())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos").isArray());
    }

    @Test
    void listaDezPorPaginaOrdenadoPorNome() throws Exception {
        salvar("Ana", "ana@teste.com", Perfil.CAIXA);

        mvc.perform(get("/usuarios").with(comoAdmin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.size").value(10))
                .andExpect(jsonPath("$.page.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].nome").value("Ana"))
                .andExpect(jsonPath("$.content[1].nome").value("Zeca"));
    }

    @Test
    void paginaNegativaRetorna400() throws Exception {
        mvc.perform(get("/usuarios?page=-1").with(comoAdmin()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void idInexistenteRetorna404() throws Exception {
        mvc.perform(get("/usuarios/{id}", UUID.randomUUID()).with(comoAdmin()))
                .andExpect(status().isNotFound());
    }

    @Test
    void atualizaEPersiste() throws Exception {
        var ana = salvar("Ana", "ana@teste.com", Perfil.VENDEDOR);

        mvc.perform(put("/usuarios/{id}", ana.getId()).with(comoAdmin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nome":"Ana Lima","email":"ana@teste.com","perfil":"CAIXA","ativo":true}
                                """))
                .andExpect(status().isOk());

        var salva = usuarioRepository.findById(ana.getId()).orElseThrow();
        assertThat(salva.getNome()).isEqualTo("Ana Lima");
        assertThat(salva.getPerfil()).isEqualTo(Perfil.CAIXA);
    }

    @Test
    void desativaSemApagar() throws Exception {
        var ana = salvar("Ana", "ana@teste.com", Perfil.VENDEDOR);

        mvc.perform(delete("/usuarios/{id}", ana.getId()).with(comoAdmin()))
                .andExpect(status().isNoContent());

        assertThat(usuarioRepository.findById(ana.getId()))
                .get().extracting(Usuario::isAtivo).isEqualTo(false);
    }

    @Test
    void adminNaoDesativaAPropriaConta() throws Exception {
        mvc.perform(delete("/usuarios/{id}", admin.getId()).with(comoAdmin()))
                .andExpect(status().is(422));
    }

    // ---------- apoio ----------

    private Usuario salvar(String nome, String email, Perfil perfil) {
        return usuarioRepository.save(Usuario.criar(nome, email, "hash", perfil));
    }

    private RequestPostProcessor comoAdmin() {
        return como(admin.getId(), "ADMIN");
    }

    private RequestPostProcessor como(UUID id, String perfil) {
        return jwt().jwt(j -> j.subject(id.toString()))
                .authorities(new SimpleGrantedAuthority("ROLE_" + perfil));
    }
}
