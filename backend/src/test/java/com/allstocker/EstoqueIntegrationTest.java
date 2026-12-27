package com.allstocker;

import com.allstocker.auth.domain.entities.Usuario;
import com.allstocker.auth.domain.enums.Perfil;
import com.allstocker.auth.infrastructure.repositories.RefreshTokenRepository;
import com.allstocker.auth.infrastructure.repositories.UsuarioRepository;
import com.allstocker.catalog.domain.entities.Produto;
import com.allstocker.catalog.infrastructure.repositories.ProdutoRepository;
import com.allstocker.inventory.application.services.EstoqueService;
import com.allstocker.inventory.domain.valueobjects.Origem;
import com.allstocker.inventory.infrastructure.repositories.MovimentacaoRepository;
import com.allstocker.shared.exception.ConflitoException;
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
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class EstoqueIntegrationTest {

    @Autowired WebApplicationContext context;
    @Autowired EstoqueService estoqueService;
    @Autowired ProdutoRepository produtoRepository;
    @Autowired UsuarioRepository usuarioRepository;
    @Autowired MovimentacaoRepository movimentacaoRepository;
    @Autowired RefreshTokenRepository tokenRepository;
    @Autowired PlatformTransactionManager transactionManager;

    private MockMvc mvc;
    private TransactionTemplate transacao;
    private Usuario estoquista;
    private Produto produto;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        transacao = new TransactionTemplate(transactionManager);
        limpar();
        estoquista = usuarioRepository.save(
                Usuario.criar("Edu", "edu@teste.com", "hash", Perfil.ESTOQUISTA));

        var novo = new Produto();
        novo.setSku("CAN-001");
        novo.setNome("Caneta");
        novo.setUnidade("UN");
        novo.setPrecoVenda(BigDecimal.TEN);
        produto = produtoRepository.save(novo);
    }

    // Os outros testes apagam os usuários, então não pode sobrar movimentação.
    @AfterEach
    void limpar() {
        movimentacaoRepository.deleteAll();
        produtoRepository.deleteAll();
        tokenRepository.deleteAll();
        usuarioRepository.deleteAll();
    }

    // ---------- endpoints ----------

    @Test
    void ajusteApareceNoExtratoDoMaisNovoParaOMaisAntigo() throws Exception {
        ajustar("10", "Inventário inicial").andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo").value("AJUSTE"));
        ajustar("8", "Perda").andExpect(status().isCreated());

        mvc.perform(get("/estoque/movimentacoes")
                        .param("produtoId", produto.getId().toString())
                        .with(como("ESTOQUISTA")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].motivo").value("Perda"))
                .andExpect(jsonPath("$.content[1].motivo").value("Inventário inicial"));

        assertThat(saldo()).isEqualByComparingTo("8");
    }

    @Test
    void semTokenRetorna401() throws Exception {
        mvc.perform(get("/estoque/movimentacoes").param("produtoId", produto.getId().toString()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void vendedorRetorna403() throws Exception {
        mvc.perform(get("/estoque/movimentacoes")
                        .param("produtoId", produto.getId().toString())
                        .with(como("VENDEDOR")))
                .andExpect(status().isForbidden());
    }

    @Test
    void ajusteSemDiferencaRetorna422() throws Exception {
        ajustar("0", "Contagem").andExpect(status().is(422));
    }

    @Test
    void ajusteInvalidoRetorna400ENaoMovimenta() throws Exception {
        ajustar("-1", "Contagem").andExpect(status().isBadRequest());
        ajustar("5", " ").andExpect(status().isBadRequest());

        assertThat(movimentacaoRepository.count()).isZero();
    }

    @Test
    void extratoDeProdutoInexistenteRetorna404() throws Exception {
        mvc.perform(get("/estoque/movimentacoes")
                        .param("produtoId", UUID.randomUUID().toString())
                        .with(como("ESTOQUISTA")))
                .andExpect(status().isNotFound());
    }

    // ---------- transação ----------

    @Test
    void movimentarExigeTransacaoAberta() {
        assertThatThrownBy(() -> estoqueService.movimentar(
                produto.getId(), BigDecimal.ONE, origem("COMPRA")))
                .isInstanceOf(IllegalTransactionStateException.class);
    }

    @Test
    void falhaDepoisDaMovimentacaoDesfazTudo() {
        assertThatThrownBy(() -> transacao.executeWithoutResult(s -> {
            estoqueService.movimentar(produto.getId(), BigDecimal.ONE, origem("COMPRA"));
            throw new IllegalStateException("falha simulada");
        })).isInstanceOf(IllegalStateException.class);

        assertThat(saldo()).isEqualByComparingTo("0");
        assertThat(movimentacaoRepository.count()).isZero();
    }

    // ---------- concorrência ----------

    @Test
    void duasSaidasSimultaneasNaoNegativamOSaldo() throws Exception {
        movimentar("1", "COMPRA");
        var largada = new CountDownLatch(1);
        var executor = Executors.newFixedThreadPool(2);
        try {
            var tentativas = new ArrayList<Future<Boolean>>();
            for (int i = 0; i < 2; i++) {
                tentativas.add(executor.submit(() -> {
                    largada.await();
                    try {
                        movimentar("-1", "VENDA");
                        return true;
                    } catch (ConflitoException e) {
                        return false;
                    }
                }));
            }
            largada.countDown();

            var resultados = new ArrayList<Boolean>();
            for (var tentativa : tentativas) {
                resultados.add(tentativa.get(10, TimeUnit.SECONDS));
            }
            assertThat(resultados).containsExactlyInAnyOrder(true, false);
        } finally {
            executor.shutdownNow();
        }

        assertThat(saldo()).isEqualByComparingTo("0");
        assertThat(movimentacaoRepository.count()).isEqualTo(2); // entrada e uma saída
    }

    // ---------- apoio ----------

    private void movimentar(String quantidade, String tipo) {
        transacao.executeWithoutResult(s -> estoqueService.movimentar(
                produto.getId(), new BigDecimal(quantidade), origem(tipo)));
    }

    private Origem origem(String tipo) {
        return new Origem(tipo, UUID.randomUUID(), estoquista.getId(), null);
    }

    private BigDecimal saldo() {
        return produtoRepository.findById(produto.getId()).orElseThrow().getSaldo();
    }

    private ResultActions ajustar(String contado, String motivo) throws Exception {
        return mvc.perform(post("/estoque/ajustes").with(como("ESTOQUISTA"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"produtoId":"%s","saldoContado":%s,"motivo":"%s"}
                        """.formatted(produto.getId(), contado, motivo)));
    }

    private RequestPostProcessor como(String perfil) {
        return jwt().jwt(j -> j.subject(estoquista.getId().toString()))
                .authorities(new SimpleGrantedAuthority("ROLE_" + perfil));
    }
}
