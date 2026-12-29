package com.allstocker.sales.application.controllers;

import com.allstocker.sales.application.dtos.OrcamentoRequest;
import com.allstocker.sales.application.dtos.OrcamentoResponse;
import com.allstocker.sales.application.services.OrcamentoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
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
public class OrcamentoController {
    public final OrcamentoService orcamentoService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrcamentoResponse criar(@RequestBody @Valid OrcamentoRequest request,
                                   @AuthenticationPrincipal Jwt jwt) {
        return orcamentoService.criar(request, UUID.fromString(jwt.getSubject()));
    }

    @PostMapping("/{id}/cancelar")
    public OrcamentoResponse cancelar(@PathVariable UUID id) {
        return orcamentoService.cancelar(id);
    }

    @PutMapping("/{id}")
    public OrcamentoResponse atualizar(@PathVariable UUID id,
                                       @RequestBody @Valid OrcamentoRequest request) {
        return orcamentoService.atualizar(id, request);
    }

    @GetMapping("/{id}")
    public OrcamentoResponse buscar(@PathVariable UUID id) {
        return orcamentoService.buscar(id);
    }

    @GetMapping
    public Page<OrcamentoResponse> listar(
            @PageableDefault(size = 10, sort = "criadoEm", direction = Sort.Direction.DESC) Pageable pageable) {
        return orcamentoService.listar(pageable);
    }
}
