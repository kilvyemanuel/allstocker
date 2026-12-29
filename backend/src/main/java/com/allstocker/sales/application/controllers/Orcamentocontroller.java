package com.allstocker.sales.application.controllers;

import com.allstocker.sales.application.dtos.OrcamentoRequest;
import com.allstocker.sales.application.dtos.OrcamentoResponse;
import com.allstocker.sales.application.services.OrcamentoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/orcamentos")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('VENDEDOR', 'CAIXA')")
public class Orcamentocontroller {
    public final OrcamentoService orcamentoService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrcamentoResponse criar(@RequestBody @Valid OrcamentoRequest request,@AuthenticationPrincipal Jwt jwt) {
        UUID usuarioId = UUID.fromString(jwt.getSubject());
        return orcamentoService.criar(request, usuarioId);

    }

    @PostMapping("/{id}")
    @ResponseStatus(HttpStatus.CREATED)
    public OrcamentoResponse cancelar(@Valid UUID orcamentoId) {
        return orcamentoService.cancelar(orcamentoId);
    }

    @PutMapping
    @ResponseStatus(HttpStatus.OK)
    public OrcamentoResponse atualizar(@RequestBody @Valid OrcamentoRequest request, @Valid UUID orcamentoId) {
        return orcamentoService.atualizar(orcamentoId, request);
    }

    @GetMapping("/{id}/cancelar")
    @ResponseStatus(HttpStatus.OK)
    public OrcamentoResponse buscar(@Valid UUID orcamentoId) {
        return orcamentoService.buscar(orcamentoId);
    }

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public Page<OrcamentoResponse> listar(@Valid Pageable pageable) {
        return orcamentoService.listar(pageable);
    }



}
