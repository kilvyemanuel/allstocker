package com.allstocker.sales.application.dtos;

import com.allstocker.cash.domain.enums.FormaPagamento;
import com.allstocker.sales.domain.entities.ItemVenda;
import com.allstocker.sales.domain.entities.Pagamento;
import com.allstocker.sales.domain.entities.Venda;
import com.allstocker.sales.domain.enums.StatusVenda;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record VendaResponse(
        UUID id,
        UUID clienteId,
        UUID usuarioId,
        UUID caixaId,
        StatusVenda status,
        BigDecimal desconto,
        BigDecimal total,
        Instant criadoEm,
        List<Item> itens,
        List<Pago> pagamentos
) {
    public record Item(
            UUID produtoId,
            String nome,
            BigDecimal quantidade,
            BigDecimal precoUnitario,
            BigDecimal subtotal
    ) {
        public static Item de(ItemVenda i) {
            return new Item(
                    i.getProduto().getId(), i.getProduto().getNome(),
                    i.getQuantidade(), i.getPrecoUnitario(), i.subtotal()
            );
        }
    }

    public record Pago(
            FormaPagamento forma,
            BigDecimal valor
    ) {
        public static Pago de(Pagamento p) {
            return new Pago(
                    p.getForma(), p.getValor()
            );
        }
    }

    public static VendaResponse de(Venda v) {
        return new VendaResponse(
                v.getId(),
                v.getCliente() == null ? null : v.getCliente().getId(),
                v.getUsuario().getId(),
                v.getCaixa() == null ? null : v.getCaixa().getId(),
                v.getStatus(), v.getDesconto(), v.getTotal(), v.getCriadoEm(),
                v.getItens().stream().map(Item::de).toList(),
                v.getPagamentos().stream().map(Pago::de).toList()
        );
    }
}
