package com.allstocker;

import com.allstocker.finance.infrastructure.repositories.TituloRepository;
import com.allstocker.partner.domain.entities.Cliente;
import com.allstocker.partner.infrastructure.repositories.ClienteRepository;
import com.allstocker.auth.domain.entities.Usuario;
import com.allstocker.auth.domain.enums.Perfil;
import com.allstocker.auth.infrastructure.repositories.UsuarioRepository;
import com.allstocker.cash.domain.entities.Caixa;
import com.allstocker.cash.infrastructure.repositories.CaixaRepository;
import com.allstocker.cash.infrastructure.repositories.MovimentoCaixaRepository;
import com.allstocker.catalog.domain.entities.Produto;
import com.allstocker.catalog.infrastructure.repositories.ProdutoRepository;
import com.allstocker.inventory.infrastructure.repositories.MovimentacaoRepository;
import com.allstocker.sales.infrastructure.repositories.OrcamentoRepository;
import com.allstocker.sales.infrastructure.repositories.VendaRepository;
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

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class OrcamentoIntegrationTest {

    @Autowired WebApplicationContext context;
    @Autowired UsuarioRepository usuarioRepository;
    @Autowired ProdutoRepository produtoRepository;
    @Autowired OrcamentoRepository orcamentoRepository;
    @Autowired VendaRepository vendaRepository;
    @Autowired TituloRepository tituloRepository;
    @Autowired ClienteRepository clienteRepository;
    @Autowired MovimentacaoRepository movimentacaoRepository;
    @Autowired CaixaRepository caixaRepository;
    @Autowired MovimentoCaixaRepository movimentoCaixaRepository;

    private MockMvc mvc;
    private Usuario operador;
    private Produto produto;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        limpar();
        operador = usuarioRepository.save(
                Usuario.criar("Olga", "olga@teste.com", "hash", Perfil.CAIXA));

        var novo = new Produto();
        novo.setSku("ORC-001");
        novo.setNome("Caderno");
        novo.setUnidade("UN");
        novo.setPrecoVenda(BigDecimal.TEN);
        novo.setSaldo(BigDecimal.valueOf(5));
        produto = produtoRepository.save(novo);
    }

    @AfterEach
    void limpar() {
        movimentoCaixaRepository.deleteAll();
        tituloRepository.deleteAll();
        vendaRepository.deleteAll();
        orcamentoRepository.deleteAll();
        clienteRepository.deleteAll();
        movimentacaoRepository.deleteAll();
        caixaRepository.deleteAll();
        produtoRepository.deleteAll();
        usuarioRepository.deleteAll();
    }

    @Test
    void converteUsandoOPrecoDoOrcamentoUmaUnicaVez() throws Exception {
        abrirCaixa();
        criar("0").andExpect(status().isCreated());

        var atual = produtoRepository.findById(produto.getId()).orElseThrow();
        atual.setPrecoVenda(BigDecimal.valueOf(15));
        produtoRepository.save(atual);

        converter("20").andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(20.0));
        converter("20").andExpect(status().isConflict());

        assertThat(saldo()).isEqualByComparingTo("3");
        assertThat(vendaRepository.count()).isEqualTo(1);
    }

    @Test
    void falhaNaConversaoMantemOrcamentoAberto() throws Exception {
        criar("0").andExpect(status().isCreated());

        converter("20").andExpect(status().isConflict()); // sem caixa aberto

        mvc.perform(get("/orcamentos/{id}", id()).with(caixa()))
                .andExpect(jsonPath("$.status").value("ABERTO"));
        assertThat(saldo()).isEqualByComparingTo("5");
    }

    @Test
    void editaECancela() throws Exception {
        criar("0").andExpect(status().isCreated());

        mvc.perform(put("/orcamentos/{id}", id()).with(caixa())
                        .contentType(MediaType.APPLICATION_JSON).content(corpo("1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(19.0));

        mvc.perform(post("/orcamentos/{id}/cancelar", id()).with(caixa()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELADO"));

        converter("19").andExpect(status().isConflict());
    }

    @Test
    void descontoAcimaDoLimiteRetorna422() throws Exception {
        criar("2.01").andExpect(status().is(422));
    }

    @Test
    void orcamentoExpiradoNaoPodeSerConvertido() throws Exception {
        criar("0").andExpect(status().isCreated());
        var orcamento = orcamentoRepository.findAll().getFirst();
        orcamento.setValidade(LocalDate.now().minusDays(2));
        orcamentoRepository.save(orcamento);

        converter("20").andExpect(status().isConflict());
    }

    @Test
    void conversaoAPrazoGeraTitulo() throws Exception {
        var cliente = novoCliente();
        mvc.perform(post("/orcamentos").with(caixa())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo("0").replaceFirst("\\{",
                                "{\"clienteId\":\"" + cliente.getId() + "\",")))
                .andExpect(status().isCreated());

        mvc.perform(post("/orcamentos/{id}/converter", id()).with(caixa())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"pagamentos":[],"parcelas":[{"vencimento":"%s","valor":20}]}
                                """.formatted(LocalDate.now().plusDays(30))))
                .andExpect(status().isCreated());

        assertThat(tituloRepository.count()).isEqualTo(1);
    }

    // ---------- apoio ----------

    private Cliente novoCliente() {
        var cliente = new Cliente();
        cliente.setNome("Maria");
        cliente.setDocumento("12345678901");
        cliente.setTelefone("79999999999");
        cliente.setEmail("maria@teste.com");
        return clienteRepository.save(cliente);
    }

    private void abrirCaixa() {
        caixaRepository.save(Caixa.abrir(operador, BigDecimal.ZERO, Instant.now()));
    }

    private String corpo(String desconto) {
        return """
                {"validade":"%s","desconto":%s,"itens":[{"produtoId":"%s","quantidade":2}]}
                """.formatted(LocalDate.now().plusDays(7), desconto, produto.getId());
    }

    private ResultActions criar(String desconto) throws Exception {
        return mvc.perform(post("/orcamentos").with(caixa())
                .contentType(MediaType.APPLICATION_JSON).content(corpo(desconto)));
    }

    private ResultActions converter(String pago) throws Exception {
        return mvc.perform(post("/orcamentos/{id}/converter", id()).with(caixa())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"pagamentos":[{"forma":"DINHEIRO","valor":%s}]}
                        """.formatted(pago)));
    }

    private Object id() {
        return orcamentoRepository.findAll().getFirst().getId();
    }

    private BigDecimal saldo() {
        return produtoRepository.findById(produto.getId()).orElseThrow().getSaldo();
    }

    private RequestPostProcessor caixa() {
        return jwt().jwt(j -> j.subject(operador.getId().toString()).claim("perfil", "CAIXA"))
                .authorities(new SimpleGrantedAuthority("ROLE_CAIXA"));
    }
}
