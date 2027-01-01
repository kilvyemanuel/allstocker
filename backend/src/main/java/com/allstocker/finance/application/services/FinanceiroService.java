package com.allstocker.finance.application.services;

import com.allstocker.shared.exception.RegraDeNegocioException;
import com.allstocker.shared.exception.ConflitoException;
import com.allstocker.finance.application.dtos.ParcelaRequest;
import com.allstocker.finance.domain.entities.Titulo;
import com.allstocker.finance.infrastructure.repositories.TituloRepository;
import com.allstocker.purchase.domain.entities.Compra;
import com.allstocker.sales.domain.entities.Venda;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class FinanceiroService {
    private final TituloRepository tituloRepository;

    @Transactional(propagation = Propagation.MANDATORY)
    public void gerarParcelas(Venda venda, List<ParcelaRequest> parcelas) {
        var ordenadas = parcelas.stream()
                .sorted(Comparator.comparing(ParcelaRequest::vencimento))
                .toList();

        for (int i = 0; i < ordenadas.size(); i++) {
            var p = ordenadas.get(i);
            tituloRepository.save(Titulo.aReceber(venda, i + 1, p.valor(), p.vencimento()));
        }
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void gerarTitulosCompra(
            Compra compra,
            List<ParcelaRequest> parcelas
    ) {
        var ordenadas = parcelas.stream()
                .sorted(Comparator.comparing(ParcelaRequest::vencimento))
                .toList();

        for (int i = 0; i < ordenadas.size(); i++) {
            var parcela = ordenadas.get(i);

            tituloRepository.save(
                    Titulo.aPagar(
                            compra,
                            i + 1,
                            parcela.valor(),
                            parcela.vencimento()
                    )
            );
        }
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void cancelarParcelas(Venda venda) {
        var titulos = tituloRepository.findByVendaId(venda.getId());

        if (titulos.stream().anyMatch(Titulo::temBaixa))
            throw new RegraDeNegocioException("Venda com parcela já baixada não pode ser cancelada");

        titulos.forEach(Titulo::cancelar);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void cancelarParcelas(Compra compra) {
        var titulos = tituloRepository.findByCompraId(compra.getId());

        if (titulos.stream().anyMatch(Titulo::temBaixa))
            throw new ConflitoException("Compra com parcela já baixada não pode ser cancelada");

        titulos.forEach(Titulo::cancelar);
    }
}
