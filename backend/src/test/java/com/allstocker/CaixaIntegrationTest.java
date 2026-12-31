package com.allstocker;

import com.allstocker.auth.domain.entities.Usuario;
import com.allstocker.auth.domain.enums.Perfil;
import com.allstocker.auth.infrastructure.repositories.RefreshTokenRepository;
import com.allstocker.auth.infrastructure.repositories.UsuarioRepository;
import com.allstocker.cash.infrastructure.repositories.CaixaRepository;
import com.allstocker.cash.infrastructure.repositories.MovimentoCaixaRepository;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class CaixaIntegrationTest {

    @Autowired WebApplicationContext context;
    @Autowired UsuarioRepository usuarioRepository;
    @Autowired RefreshTokenRepository tokenRepository;
    @Autowired CaixaRepository caixaRepository;
    @Autowired MovimentoCaixaRepository movimentoRepository;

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
        movimentoRepository.deleteAll();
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
    void suprimentoESangriaAlteramOEsperado() throws Exception {
        abrir("100").andExpect(status().isCreated());
        var id = caixaId();

        movimentar(id, "SUPRIMENTO", "50").andExpect(status().isCreated());
        movimentar(id, "SANGRIA", "30").andExpect(status().isCreated());

        mvc.perform(get("/caixas/{id}", id).with(como(operador.getId(), "CAIXA")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.esperado").value(120.0));
    }

    @Test
    void sangriaMaiorQueOCaixaRetorna422() throws Exception {
        abrir("10");

        movimentar(caixaId(), "SANGRIA", "10.01").andExpect(status().is(422));
    }

    @Test
    void outroTipoDeMovimentoRetorna422() throws Exception {
        abrir("10");

        movimentar(caixaId(), "VENDA", "5").andExpect(status().is(422));
    }

    @Test
    void financeiroConsultaMasNaoMovimenta() throws Exception {
        abrir("10");
        var id = caixaId();
        var financeiro = como(UUID.randomUUID(), "FINANCEIRO");

        mvc.perform(get("/caixas/{id}", id).with(financeiro))
                .andExpect(status().isOk());
        mvc.perform(post("/caixas/{id}/movimentos", id).with(financeiro)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipo\":\"SUPRIMENTO\",\"valor\":5}"))
                .andExpect(status().isForbidden());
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

    @Test
    void listaSomenteOsPropriosOuTodosConformeOPerfil() throws Exception {
        abrir("10");

        mvc.perform(get("/caixas").with(como(operador.getId(), "CAIXA")))
                .andExpect(jsonPath("$.page.totalElements").value(1));
        mvc.perform(get("/caixas").with(como(UUID.randomUUID(), "CAIXA")))
                .andExpect(jsonPath("$.page.totalElements").value(0));
        mvc.perform(get("/caixas").with(como(UUID.randomUUID(), "FINANCEIRO")))
                .andExpect(jsonPath("$.page.totalElements").value(1));
    }

    @Test
    void fechamentoSemDiferencaDispensaJustificativa() throws Exception {
        abrir("100");
        var id = caixaId();
        movimentar(id, "SANGRIA", "30");

        fechar(id, "{\"contado\":70}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FECHADO"))
                .andExpect(jsonPath("$.esperado").value(70.0))
                .andExpect(jsonPath("$.diferenca").value(0.0));
    }

    @Test
    void diferencaExigeJustificativa() throws Exception {
        abrir("100");
        var id = caixaId();

        fechar(id, "{\"contado\":90}").andExpect(status().is(422));
        fechar(id, "{\"contado\":90,\"justificativa\":\" \"}").andExpect(status().is(422));
        fechar(id, "{\"contado\":90,\"justificativa\":\"Troco errado\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.diferenca").value(-10.0))
                .andExpect(jsonPath("$.justificativa").value("Troco errado"));
    }

    @Test
    void caixaFechadoNaoAceitaMovimentoNemNovoFechamento() throws Exception {
        abrir("10");
        var id = caixaId();
        fechar(id, "{\"contado\":10}").andExpect(status().isOk());

        movimentar(id, "SUPRIMENTO", "5").andExpect(status().isConflict());
        fechar(id, "{\"contado\":10}").andExpect(status().isConflict());
        abrir("20").andExpect(status().isCreated());
    }

    private ResultActions fechar(UUID id, String corpo) throws Exception {
        return mvc.perform(post("/caixas/{id}/fechar", id).with(como(operador.getId(), "CAIXA"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo));
    }

    private ResultActions abrir(String saldo) throws Exception {
        return mvc.perform(post("/caixas/abrir").with(como(operador.getId(), "CAIXA"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"saldoInicial\":%s}".formatted(saldo)));
    }

    private ResultActions movimentar(UUID id, String tipo, String valor) throws Exception {
        return mvc.perform(post("/caixas/{id}/movimentos", id).with(como(operador.getId(), "CAIXA"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"tipo\":\"%s\",\"valor\":%s}".formatted(tipo, valor)));
    }

    private UUID caixaId() {
        return caixaRepository.findAll().getFirst().getId();
    }

    private RequestPostProcessor como(UUID id, String perfil) {
        return jwt().jwt(j -> j.subject(id.toString()).claim("perfil", perfil))
                .authorities(new SimpleGrantedAuthority("ROLE_" + perfil));
    }
}
