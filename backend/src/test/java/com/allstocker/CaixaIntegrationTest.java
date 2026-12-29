package com.allstocker;

import com.allstocker.auth.domain.entities.Usuario;
import com.allstocker.auth.domain.enums.Perfil;
import com.allstocker.auth.infrastructure.repositories.RefreshTokenRepository;
import com.allstocker.auth.infrastructure.repositories.UsuarioRepository;
import com.allstocker.cash.infrastructure.repositories.CaixaRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class CaixaIntegrationTest {

    @Autowired WebApplicationContext context;
    @Autowired UsuarioRepository usuarioRepository;
    @Autowired RefreshTokenRepository tokenRepository;
    @Autowired CaixaRepository caixaRepository;

    private MockMvc mvc;
    private Usuario operador;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        limpar();
        operador = usuarioRepository.save(
                Usuario.criar("Caio", "caio@teste.com", "hash", Perfil.CAIXA));
    }

    // Os outros testes apagam os usuários, então não pode sobrar caixa.
    @AfterEach
    void limpar() {
        caixaRepository.deleteAll();
        tokenRepository.deleteAll();
        usuarioRepository.deleteAll();
    }

    @Test
    void segundoCaixaAbertoERecusado() throws Exception {
        abrir("100").andExpect(status().isCreated());
        abrir("50").andExpect(status().isConflict());
    }

    @Test
    void caixaDeOutroOperadorRetorna404MasAdminAcessa() throws Exception {
        abrir("10");
        var id = caixaId();

        mvc.perform(get("/caixas/{id}", id).with(como(UUID.randomUUID(), "CAIXA")))
                .andExpect(status().isNotFound());
        mvc.perform(get("/caixas/{id}", id).with(como(UUID.randomUUID(), "ADMIN")))
                .andExpect(status().isOk());
    }

    @Test
    void vendedorNaoAbreCaixa() throws Exception {
        mvc.perform(post("/caixas/abrir").with(como(operador.getId(), "VENDEDOR"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"saldoInicial\":10}"))
                .andExpect(status().isForbidden());
    }

    private ResultActions abrir(String saldo) throws Exception {
        return mvc.perform(post("/caixas/abrir").with(como(operador.getId(), "CAIXA"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"saldoInicial\":%s}".formatted(saldo)));
    }

    private UUID caixaId() {
        return caixaRepository.findAll().getFirst().getId();
    }

    private RequestPostProcessor como(UUID id, String perfil) {
        return jwt().jwt(j -> j.subject(id.toString()).claim("perfil", perfil))
                .authorities(new SimpleGrantedAuthority("ROLE_" + perfil));
    }
}
