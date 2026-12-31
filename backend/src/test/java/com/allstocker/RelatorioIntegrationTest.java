package com.allstocker;

import com.allstocker.auth.domain.entities.Usuario;
import com.allstocker.auth.domain.enums.Perfil;
import com.allstocker.auth.infrastructure.repositories.UsuarioRepository;
import com.allstocker.cash.domain.entities.Caixa;
import com.allstocker.cash.infrastructure.repositories.CaixaRepository;
import com.allstocker.catalog.domain.entities.Produto;
import com.allstocker.catalog.infrastructure.repositories.ProdutoRepository;
import com.allstocker.finance.domain.entities.Titulo;
import com.allstocker.finance.infrastructure.repositories.TituloRepository;
import com.allstocker.partner.domain.entities.Cliente;
import com.allstocker.partner.infrastructure.repositories.ClienteRepository;
import com.allstocker.sales.domain.entities.Venda;
import com.allstocker.sales.infrastructure.repositories.VendaRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class RelatorioIntegrationTest {
    private static final LocalDate HOJE = LocalDate.now(ZoneId.of("America/Maceio"));

    @Autowired WebApplicationContext context;
    @Autowired UsuarioRepository usuarioRepository;
    @Autowired ProdutoRepository produtoRepository;
    @Autowired ClienteRepository clienteRepository;
    @Autowired VendaRepository vendaRepository;
    @Autowired TituloRepository tituloRepository;
    @Autowired CaixaRepository caixaRepository;

    private MockMvc mvc;
    private Usuario admin;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        limpar();
        admin = usuarioRepository.save(Usuario.criar("Ana", "ana@teste.com", "hash", Perfil.ADMIN));

        var produto = new Produto();
        produto.setSku("REL-001");
        produto.setNome("Caneta");
        produto.setUnidade("UN");
        produto.setPrecoVenda(BigDecimal.TEN);
        produto.setSaldo(BigDecimal.ONE);
        produto.setEstoqueMinimo(BigDecimal.valueOf(5));
        produto = produtoRepository.save(produto);

        var cliente = new Cliente();
        cliente.setNome("=1+1;Maria");
        cliente.setDocumento("98765432100");
        cliente.setTelefone("79999999999");
        cliente.setEmail("relatorio@teste.com");
        cliente = clienteRepository.save(cliente);

        var venda = Venda.nova(cliente, admin, Instant.now());
        venda.adicionarItem(produto, BigDecimal.valueOf(2));
        venda = vendaRepository.save(venda);

        tituloRepository.save(Titulo.aReceber(venda, 1, BigDecimal.TEN, HOJE.minusDays(1)));
        tituloRepository.save(Titulo.aReceber(venda, 2, BigDecimal.TEN, HOJE.plusDays(3)));

        caixaRepository.save(Caixa.abrir(admin, BigDecimal.valueOf(100), Instant.now()));
    }

    @AfterEach
    void limpar() {
        tituloRepository.deleteAll();
        vendaRepository.deleteAll();
        caixaRepository.deleteAll();
        clienteRepository.deleteAll();
        produtoRepository.deleteAll();
        usuarioRepository.deleteAll();
    }

    @Test
    void adminVeOPainelCompleto() throws Exception {
        mvc.perform(get("/relatorios/painel").with(como("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.vendasDoDia").value(20.0))
                .andExpect(jsonPath("$.qtdVendasDoDia").value(1))
                .andExpect(jsonPath("$.caixaAberto").value(true))
                .andExpect(jsonPath("$.saldoCaixa").value(100.0))
                .andExpect(jsonPath("$.titulosVencendo").value(1))
                .andExpect(jsonPath("$.titulosVencidos").value(1))
                .andExpect(jsonPath("$.produtosEstoqueBaixo").value(1));
    }

    @Test
    void estoquistaVeSomenteOEstoque() throws Exception {
        mvc.perform(get("/relatorios/painel").with(como("ESTOQUISTA")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.produtosEstoqueBaixo").value(1))
                .andExpect(jsonPath("$.vendasDoDia").value(nullValue()))
                .andExpect(jsonPath("$.saldoCaixa").value(nullValue()))
                .andExpect(jsonPath("$.titulosVencidos").value(nullValue()));
    }

    @Test
    void financeiroExportaCsvSemFormulas() throws Exception {
        var csv = mvc.perform(get("/relatorios/vendas.csv").with(como("FINANCEIRO"))
                        .param("de", HOJE.toString()).param("ate", HOJE.toString()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        assertThat(csv)
                .startsWith("\uFEFFData;Cliente")
                .contains("\"'=1+1;Maria\";Ana;0")
                .contains("20,00;CONFIRMADA");
    }

    @Test
    void csvRecusaPerfilEPeriodoInvalidos() throws Exception {
        mvc.perform(get("/relatorios/vendas.csv").with(como("CAIXA"))
                        .param("de", HOJE.toString()).param("ate", HOJE.toString()))
                .andExpect(status().isForbidden());

        mvc.perform(get("/relatorios/vendas.csv").with(como("ADMIN"))
                        .param("de", HOJE.toString()).param("ate", HOJE.minusDays(1).toString()))
                .andExpect(status().is(422));
    }

    private RequestPostProcessor como(String perfil) {
        return jwt().jwt(j -> j.subject(admin.getId().toString()).claim("perfil", perfil))
                .authorities(new SimpleGrantedAuthority("ROLE_" + perfil));
    }
}
