package com.allstocker.inventory.application.services;

import com.allstocker.auth.domain.entities.Usuario;
import com.allstocker.auth.domain.enums.Perfil;
import com.allstocker.auth.infrastructure.repositories.UsuarioRepository;
import com.allstocker.catalog.domain.entities.Produto;
import com.allstocker.catalog.infrastructure.repositories.ProdutoRepository;
import com.allstocker.inventory.application.dtos.AjusteRequest;
import com.allstocker.inventory.domain.entities.MovimentacaoEstoque;
import com.allstocker.inventory.domain.enums.TipoMovimentacao;
import com.allstocker.inventory.domain.valueobjects.Origem;
import com.allstocker.inventory.infrastructure.repositories.MovimentacaoRepository;
import com.allstocker.shared.exception.ConflitoException;
import com.allstocker.shared.exception.NaoEncontradoException;
import com.allstocker.shared.exception.RegraDeNegocioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EstoqueServiceTest {

    @Mock ProdutoRepository produtoRepository;
    @Mock MovimentacaoRepository movimentacaoRepository;
    @Mock UsuarioRepository usuarioRepository;
    @InjectMocks EstoqueService service;

    private final UUID produtoId = UUID.randomUUID();
    private final UUID usuarioId = UUID.randomUUID();
    private Produto produto;

    @BeforeEach
    void preparar() {
        produto = new Produto();
        produto.setId(produtoId);
        produto.setSku("CAN-001");
        produto.setSaldo(new BigDecimal("10.000"));
    }

    @ParameterizedTest
    @CsvSource({"15, 5", "8, -2", "0, -10"})
    void ajusteMovimentaADiferenca(String contado, String diferenca) {
        existe();
        prepararGravacao();

        var response = service.ajustar(ajuste(contado, "  Contagem  "), usuarioId);

        assertThat(response.tipo()).isEqualTo(TipoMovimentacao.AJUSTE);
        assertThat(response.quantidade()).isEqualByComparingTo(diferenca);
        assertThat(response.saldoResultante()).isEqualByComparingTo(contado);
        assertThat(response.motivo()).isEqualTo("Contagem");
        assertThat(response.origemTipo()).isEqualTo("AJUSTE");
        assertThat(response.origemId()).isNull();
        assertThat(response.usuarioId()).isEqualTo(usuarioId);
        assertThat(produto.getSaldo()).isEqualByComparingTo(contado);
    }

    @Test
    void ajusteSemDiferencaERecusado() {
        existe();

        assertThatThrownBy(() -> service.ajustar(ajuste("10", "Contagem"), usuarioId))
                .isInstanceOf(RegraDeNegocioException.class);

        verifyNoInteractions(movimentacaoRepository);
    }

    @ParameterizedTest
    @CsvSource({
            "COMPRA,  5, ENTRADA, 15",
            "VENDA,  -5, SAIDA,    5",
            "VENDA,   5, ESTORNO, 15",
            "COMPRA, -5, ESTORNO,  5",
            "VENDA, -10, SAIDA,    0"
    })
    void movimentarDefineOTipoEOSaldo(String origem, String quantidade,
                                      TipoMovimentacao tipo, String saldo) {
        existe();
        prepararGravacao();

        var resultado = service.movimentar(produtoId, new BigDecimal(quantidade),
                new Origem(origem, UUID.randomUUID(), usuarioId, null));

        assertThat(resultado.getSaldo()).isEqualByComparingTo(saldo);
        verify(movimentacaoRepository).save(argThat(m -> m.getTipo() == tipo));
    }

    @Test
    void saldoNuncaFicaNegativo() {
        existe();
        var origem = new Origem("VENDA", UUID.randomUUID(), usuarioId, null);

        assertThatThrownBy(() -> service.movimentar(produtoId, new BigDecimal("-11"), origem))
                .isInstanceOf(ConflitoException.class)
                .hasMessageContaining("CAN-001");

        assertThat(produto.getSaldo()).isEqualByComparingTo("10");
        verifyNoInteractions(movimentacaoRepository);
    }

    @Test
    void produtoInexistenteFalha() {
        when(produtoRepository.findByIdForUpdate(produtoId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.ajustar(ajuste("1", "Contagem"), usuarioId))
                .isInstanceOf(NaoEncontradoException.class);
    }

    @Test
    void extratoDeProdutoInexistenteFalha() {
        when(produtoRepository.existsById(produtoId)).thenReturn(false);

        assertThatThrownBy(() -> service.extrato(produtoId, PageRequest.of(0, 10)))
                .isInstanceOf(NaoEncontradoException.class);

        verifyNoInteractions(movimentacaoRepository);
    }

    private AjusteRequest ajuste(String contado, String motivo) {
        return new AjusteRequest(produtoId, new BigDecimal(contado), motivo);
    }

    private void existe() {
        when(produtoRepository.findByIdForUpdate(produtoId)).thenReturn(Optional.of(produto));
    }

    private void prepararGravacao() {
        var usuario = Usuario.criar("Edu", "edu@teste.com", "hash", Perfil.ESTOQUISTA);
        ReflectionTestUtils.setField(usuario, "id", usuarioId);
        when(usuarioRepository.getReferenceById(usuarioId)).thenReturn(usuario);
        when(movimentacaoRepository.save(any(MovimentacaoEstoque.class)))
                .thenAnswer(i -> i.getArgument(0));
    }
}
