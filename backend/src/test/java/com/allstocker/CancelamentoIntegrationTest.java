package com.allstocker;

import com.allstocker.auth.domain.entities.Usuario;
import com.allstocker.auth.domain.enums.Perfil;
import com.allstocker.auth.infrastructure.repositories.RefreshTokenRepository;
import com.allstocker.auth.infrastructure.repositories.UsuarioRepository;
import com.allstocker.cash.domain.entities.Caixa;
import com.allstocker.cash.domain.enums.FormaPagamento;
import com.allstocker.cash.infrastructure.repositories.CaixaRepository;
import com.allstocker.cash.infrastructure.repositories.MovimentoCaixaRepository;
import com.allstocker.catalog.domain.entities.Produto;
import com.allstocker.catalog.infrastructure.repositories.ProdutoRepository;
import com.allstocker.finance.domain.enums.StatusTitulo;
import com.allstocker.finance.infrastructure.repositories.TituloRepository;
import com.allstocker.inventory.infrastructure.repositories.MovimentacaoRepository;
import com.allstocker.partner.domain.entities.Cliente;
import com.allstocker.partner.domain.entities.Fornecedor;
import com.allstocker.partner.infrastructure.repositories.ClienteRepository;
import com.allstocker.partner.infrastructure.repositories.FornecedorRepository;
import com.allstocker.purchase.infrastructure.repositories.CompraRepository;
import com.allstocker.sales.infrastructure.repositories.VendaRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class CancelamentoIntegrationTest {

    @Autowired WebApplicationContext context;
    @Autowired UsuarioRepository usuarioRepository;
    @Autowired RefreshTokenRepository tokenRepository;
    @Autowired ProdutoRepository produtoRepository;
    @Autowired ClienteRepository clienteRepository;
    @Autowired FornecedorRepository fornecedorRepository;
    @Autowired MovimentacaoRepository movimentacaoRepository;
    @Autowired CaixaRepository caixaRepository;
    @Autowired MovimentoCaixaRepository movimentoCaixaRepository;
    @Autowired VendaRepository vendaRepository;
    @Autowired CompraRepository compraRepository;
    @Autowired TituloRepository tituloRepository;

    private MockMvc mvc;
    private Usuario admin;
    private Produto produto;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        limpar();
        admin = usuarioRepository.save(Usuario.criar("Ada", "ada@teste.com", "hash", Perfil.ADMIN));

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
        compraRepository.deleteAll();
        clienteRepository.deleteAll();
        fornecedorRepository.deleteAll();
        movimentacaoRepository.deleteAll();
        caixaRepository.deleteAll();
        produtoRepository.deleteAll();
        tokenRepository.deleteAll();
        usuarioRepository.deleteAll();
    }

    // ---------- venda ----------

    @Test
    void cancelarVendaAVistaDevolveEstoqueEDinheiroMantendoOHistorico() throws Exception {
        abrirCaixa();
        var venda = venderAVista();

        cancelarVenda(venda, "ADMIN").andExpect(status().isOk());

        assertThat(saldo()).isEqualByComparingTo("5");
        assertThat(movimentacaoRepository.count()).isEqualTo(2);
        assertThat(movimentoCaixaRepository.count()).isEqualTo(2);
        var caixaId = caixaRepository.findAll().getFirst().getId();
        assertThat(movimentoCaixaRepository.somarPorForma(caixaId, FormaPagamento.DINHEIRO))
                .isEqualByComparingTo("0");
    }

    @Test
    void cancelarVendaAPrazoCancelaAsParcelas() throws Exception {
        var venda = venderAPrazo();

        cancelarVenda(venda, "ADMIN").andExpect(status().isOk());

        assertThat(tituloRepository.findAll())
                .allMatch(t -> t.getStatus() == StatusTitulo.CANCELADO);
        assertThat(saldo()).isEqualByComparingTo("5");
    }

    @Test
    void vendaComParcelaBaixadaRetorna422() throws Exception {
        var venda = venderAPrazo();
        var titulo = tituloRepository.findAll().getFirst();
        ReflectionTestUtils.setField(titulo, "saldoAberto", BigDecimal.ONE);
        tituloRepository.save(titulo);

        cancelarVenda(venda, "ADMIN").andExpect(status().is(422));

        assertThat(saldo()).isEqualByComparingTo("4");
    }

    @Test
    void cancelarDuasVezesRetorna409() throws Exception {
        var venda = venderAPrazo();

        cancelarVenda(venda, "ADMIN").andExpect(status().isOk());
        cancelarVenda(venda, "ADMIN").andExpect(status().isConflict());

        assertThat(saldo()).isEqualByComparingTo("5");
    }

    @Test
    void somenteOAdminCancelaVenda() throws Exception {
        var venda = venderAPrazo();

        cancelarVenda(venda, "CAIXA").andExpect(status().isForbidden());
    }

    @Test
    void semCaixaAbertoNadaEDesfeito() throws Exception {
        abrirCaixa();
        var venda = venderAVista();
        var caixa = caixaRepository.findAll().getFirst();
        caixa.fechar(BigDecimal.TEN, BigDecimal.TEN, null, Instant.now());
        caixaRepository.save(caixa);

        cancelarVenda(venda, "ADMIN").andExpect(status().isConflict());

        assertThat(saldo()).isEqualByComparingTo("4");
        assertThat(movimentacaoRepository.count()).isEqualTo(1);
    }

    // ---------- compra ----------

    @Test
    void cancelarCompraTiraDoEstoqueECancelaOTitulo() throws Exception {
        var compra = comprar(3);

        cancelarCompra(compra).andExpect(status().isOk());

        assertThat(saldo()).isEqualByComparingTo("5");
        assertThat(tituloRepository.findAll())
                .allMatch(t -> t.getStatus() == StatusTitulo.CANCELADO);
        assertThat(movimentacaoRepository.count()).isEqualTo(2);
        cancelarCompra(compra).andExpect(status().isConflict());
    }

    @Test
    void compraSemSaldoParaEstornoRetorna409ENadaMuda() throws Exception {
        var compra = comprar(3);
        var atual = produtoRepository.findById(produto.getId()).orElseThrow();
        atual.setSaldo(BigDecimal.valueOf(2));
        produtoRepository.save(atual);

        cancelarCompra(compra).andExpect(status().isConflict());

        assertThat(saldo()).isEqualByComparingTo("2");
        assertThat(tituloRepository.findAll())
                .allMatch(t -> t.getStatus() == StatusTitulo.ABERTO);
    }

    @Test
    void compraComParcelaBaixadaRetorna409() throws Exception {
        var compra = comprar(3);
        var titulo = tituloRepository.findAll().getFirst();
        ReflectionTestUtils.setField(titulo, "saldoAberto", BigDecimal.ONE);
        tituloRepository.save(titulo);

        cancelarCompra(compra).andExpect(status().isConflict());

        assertThat(saldo()).isEqualByComparingTo("8");
    }

    // ---------- apoio ----------

    private void abrirCaixa() {
        caixaRepository.save(Caixa.abrir(admin, BigDecimal.ZERO, Instant.now()));
    }

    private UUID venderAVista() throws Exception {
        enviar("/vendas", """
                {"itens":[{"produtoId":"%s","quantidade":1}],
                 "pagamentos":[{"forma":"DINHEIRO","valor":10}]}
                """.formatted(produto.getId()), "ADMIN").andExpect(status().isCreated());
        return vendaRepository.findAll().getFirst().getId();
    }

    private UUID venderAPrazo() throws Exception {
        var cliente = new Cliente();
        cliente.setNome("Maria");
        cliente.setDocumento("12345678901");
        cliente.setTelefone("79999999999");
        cliente.setEmail("maria@teste.com");
        cliente = clienteRepository.save(cliente);

        enviar("/vendas", """
                {"clienteId":"%s","itens":[{"produtoId":"%s","quantidade":1}],
                 "pagamentos":[],"parcelas":[{"vencimento":"%s","valor":10}]}
                """.formatted(cliente.getId(), produto.getId(), LocalDate.now().plusDays(30)), "ADMIN")
                .andExpect(status().isCreated());
        return vendaRepository.findAll().getFirst().getId();
    }

    private UUID comprar(int quantidade) throws Exception {
        var fornecedor = new Fornecedor();
        fornecedor.setNome("Distribuidora");
        fornecedor.setDocumento("12345678000199");
        fornecedor.setTelefone("79999999999");
        fornecedor.setEmail("distribuidora@teste.com");
        fornecedor = fornecedorRepository.save(fornecedor);

        enviar("/compras", """
                {"fornecedorId":"%s","data":"%s",
                 "itens":[{"produtoId":"%s","quantidade":%d,"custoUnitario":2}],
                 "parcelas":[{"vencimento":"%s","valor":%d}]}
                """.formatted(fornecedor.getId(), LocalDate.now(), produto.getId(), quantidade,
                LocalDate.now().plusDays(30), quantidade * 2), "ADMIN")
                .andExpect(status().isCreated());
        return compraRepository.findAll().getFirst().getId();
    }

    private ResultActions cancelarVenda(UUID id, String perfil) throws Exception {
        return mvc.perform(post("/vendas/{id}/cancelar", id).with(como(perfil)));
    }

    private ResultActions cancelarCompra(UUID id) throws Exception {
        return mvc.perform(post("/compras/{id}/cancelar", id).with(como("ADMIN")));
    }

    private ResultActions enviar(String url, String corpo, String perfil) throws Exception {
        return mvc.perform(post(url).with(como(perfil))
                .contentType(MediaType.APPLICATION_JSON)
                .content(corpo));
    }

    private BigDecimal saldo() {
        return produtoRepository.findById(produto.getId()).orElseThrow().getSaldo();
    }

    private RequestPostProcessor como(String perfil) {
        return jwt().jwt(j -> j.subject(admin.getId().toString()).claim("perfil", perfil))
                .authorities(new SimpleGrantedAuthority("ROLE_" + perfil));
    }
}
