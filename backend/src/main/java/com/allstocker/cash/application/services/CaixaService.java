package com.allstocker.cash.application.services;

import com.allstocker.auth.infrastructure.repositories.UsuarioRepository;
import com.allstocker.cash.application.dtos.AbrirCaixaRequest;
import com.allstocker.cash.application.dtos.CaixaResponse;
import com.allstocker.cash.domain.entities.Caixa;
import com.allstocker.cash.domain.enums.StatusCaixa;
import com.allstocker.cash.infrastructure.repositories.CaixaRepository;
import com.allstocker.shared.exception.ConflitoException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class CaixaService {
    private final CaixaRepository caixaRepository;
    private final UsuarioRepository usuarioRepository;
    private final Clock clock;

    public CaixaResponse abrir(AbrirCaixaRequest req, UUID operadorId) {
        if (caixaRepository.existsByOperadorIdAndStatus(operadorId, StatusCaixa.ABERTO))
            throw new ConflitoException("Você já tem um caixa aberto");

        var caixa = Caixa.abrir(usuarioRepository.getReferenceById(operadorId),
                req.saldoInicial(), clock.instant());
        return responder(caixaRepository.save(caixa));
    }

    private CaixaResponse responder(Caixa caixa) {
        // Sem movimentos ainda, o esperado é o saldo inicial
        return CaixaResponse.de(caixa, caixa.getSaldoInicial());
    }
}
