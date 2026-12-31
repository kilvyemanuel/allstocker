package com.allstocker;

import com.allstocker.finance.infrastructure.repositories.TituloRepository;
import com.allstocker.partner.domain.entities.Cliente;
import com.allstocker.partner.infrastructure.repositories.ClienteRepository;
import java.time.LocalDate;
import com.allstocker.auth.domain.entities.Usuario;
import com.allstocker.auth.domain.enums.Perfil;
import com.allstocker.auth.infrastructure.repositories.RefreshTokenRepository;
import com.allstocker.auth.infrastructure.repositories.UsuarioRepository;
import com.allstocker.cash.domain.entities.Caixa;
import com.allstocker.cash.infrastructure.repositories.CaixaRepository;
import com.allstocker.cash.infrastructure.repositories.MovimentoCaixaRepository;
import com.allstocker.catalog.domain.entities.Produto;
import com.allstocker.catalog.infrastructure.repositories.ProdutoRepository;
import com.allstocker.inventory.infrastructure.repositories.MovimentacaoRepository;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class VendaIntegrationTest {

    @Autowired WebApplicationContext context;
    @Autowired UsuarioRepository usuarioRepository;
    @Autowired RefreshTokenRepository tokenRepository;
    @Autowired ProdutoRepository produtoRepository;
    @Autowired MovimentacaoRepository movimentacaoRepository;
    @Autowired CaixaRepository caixaRepository;
    @Autowired MovimentoCaixaRepository movimentoCaixaRepository;
    @Autowired VendaRepository vendaRepository;
    @Autowired TituloRepository tituloRepository;
    @Autowired ClienteRepository clienteRepository;

    private MockMvc mvc;
    private Usuario operador;
    private Produto produto;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        limpar();
        operador = usuarioRepository.save(
                Usuario.criar("Caio", "caio@teste.com", "hash", Perfil.CAIXA));

        var novo = new Produto();
        novo.setSku("CAN-001");
        novo.setNome("Caneta");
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
        clienteRepository.deleteAll();
        movimentacaoRepository.deleteAll();
        caixaRepository.deleteAll();
        produtoRepository.deleteAll();
        tokenRepository.deleteAll();
        usuarioRepository.deleteAll();
    }

    @Test
    void vendaAVistaBaixaEstoqueELancaNoCaixa() throws Exception {
        abrirCaixa();

        vender(2, "0", "20").andExpect(status().isCreated())
                .andExpect(jsonPath("$.total").value(20.0));

        assertThat(saldo()).isEqualByComparingTo("3");
        assertThat(movimentacaoRepository.count()).isEqualTo(1);
        assertThat(movimentoCaixaRepository.count()).isEqualTo(1);
    }

    @Test
    void faltaDeEstoqueNaoGravaNada() throws Exception {
        abrirCaixa();

        vender(6, "0", "60").andExpect(status().isConflict());

        nadaGravado();
    }

    @Test
    void semCaixaAbertoRetorna409() throws Exception {
        vender(1, "0", "10").andExpect(status().isConflict());

        nadaGravado();
    }

    @Test
    void pagamentoDiferenteDoTotalRetorna422() throws Exception {
        abrirCaixa();

        vender(2, "0", "19.99").andExpect(status().is(422));

        nadaGravado();
    }

    @Test
    void descontoAcimaDeDezPorCentoRetorna422() throws Exception {
        abrirCaixa();

        vender(1, "1.01", "8.99").andExpect(status().is(422));
        vender(1, "1.00", "9.00").andExpect(status().isCreated());
    }

    @Test
    void consultaAVendaNaListaEPeloId() throws Exception {
        abrirCaixa();
        vender(1, "0", "10").andExpect(status().isCreated());
        var id = vendaRepository.findAll().getFirst().getId();

        mvc.perform(get("/vendas").with(como("VENDEDOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(1));
        mvc.perform(get("/vendas/{id}", id).with(como("VENDEDOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itens[0].nome").value("Caneta"));
    }

    @Test
    void parcelasSomamExatamenteOValorAPrazo() throws Exception {
        precoCem();

        venderAPrazo("VENDEDOR", novoCliente().getId(), "[]", "33.33", "33.33", "33.34")
                .andExpect(status().isCreated());

        assertThat(tituloRepository.findAll()).hasSize(3);
        assertThat(tituloRepository.findAll().stream()
                .map(t -> t.getValor()).reduce(BigDecimal.ZERO, BigDecimal::add))
                .isEqualByComparingTo("100");
        assertThat(movimentoCaixaRepository.count()).isZero();
    }

    @Test
    void parcelasQueNaoFechamRetornam422() throws Exception {
        precoCem();

        venderAPrazo("VENDEDOR", novoCliente().getId(), "[]", "33.33", "33.33", "33.33")
                .andExpect(status().is(422));

        nadaGravado();
        assertThat(tituloRepository.count()).isZero();
    }

    @Test
    void vendaAPrazoSemClienteRetorna422() throws Exception {
        precoCem();

        venderAPrazo("VENDEDOR", null, "[]", "100").andExpect(status().is(422));

        nadaGravado();
    }

    @Test
    void entradaVaiParaOCaixaERestanteViraTitulo() throws Exception {
        precoCem();
        abrirCaixa();

        venderAPrazo("CAIXA", novoCliente().getId(),
                "[{\"forma\":\"DINHEIRO\",\"valor\":40}]", "60")
                .andExpect(status().isCreated());

        assertThat(movimentoCaixaRepository.count()).isEqualTo(1);
        assertThat(tituloRepository.findAll().getFirst().getValor()).isEqualByComparingTo("60");
    }

    // ---------- apoio ----------

    private void precoCem() {
        produto.setPrecoVenda(BigDecimal.valueOf(100));
        produto = produtoRepository.save(produto);
    }

    private Cliente novoCliente() {
        var cliente = new Cliente();
        cliente.setNome("Maria");
        cliente.setDocumento("12345678901");
        cliente.setTelefone("79999999999");
        cliente.setEmail("maria@teste.com");
        return clienteRepository.save(cliente);
    }

    private ResultActions venderAPrazo(String perfil, Object clienteId, String pagamentos,
                                       String... valores) throws Exception {
        var parcelas = new StringBuilder();
        for (int i = 0; i < valores.length; i++) {
            if (i > 0) parcelas.append(',');
            parcelas.append("{\"vencimento\":\"%s\",\"valor\":%s}"
                    .formatted(LocalDate.now().plusMonths(i + 1), valores[i]));
        }
        var cliente = clienteId == null ? "null" : "\"" + clienteId + "\"";

        return mvc.perform(post("/vendas").with(como(perfil))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"clienteId":%s,"itens":[{"produtoId":"%s","quantidade":1}],
                         "pagamentos":%s,"parcelas":[%s]}
                        """.formatted(cliente, produto.getId(), pagamentos, parcelas)));
    }

    private void abrirCaixa() {
        caixaRepository.save(Caixa.abrir(operador, BigDecimal.ZERO, Instant.now()));
    }

    private ResultActions vender(int quantidade, String desconto, String pago) throws Exception {
        return mvc.perform(post("/vendas").with(como("CAIXA"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"desconto":%s,"itens":[{"produtoId":"%s","quantidade":%d}],
                         "pagamentos":[{"forma":"DINHEIRO","valor":%s}]}
                        """.formatted(desconto, produto.getId(), quantidade, pago)));
    }

    private void nadaGravado() {
        assertThat(saldo()).isEqualByComparingTo("5");
        assertThat(vendaRepository.count()).isZero();
        assertThat(movimentacaoRepository.count()).isZero();
        assertThat(movimentoCaixaRepository.count()).isZero();
    }

    private BigDecimal saldo() {
        return produtoRepository.findById(produto.getId()).orElseThrow().getSaldo();
    }

    private RequestPostProcessor como(String perfil) {
        return jwt().jwt(j -> j.subject(operador.getId().toString()).claim("perfil", perfil))
                .authorities(new SimpleGrantedAuthority("ROLE_" + perfil));
    }
}
