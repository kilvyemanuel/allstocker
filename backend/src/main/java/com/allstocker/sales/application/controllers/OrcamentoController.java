package com.allstocker.sales.application.controllers;

import com.allstocker.sales.application.dtos.ConversaoRequest;
import com.allstocker.sales.application.dtos.OrcamentoRequest;
import com.allstocker.sales.application.dtos.OrcamentoResponse;
import com.allstocker.sales.application.dtos.VendaResponse;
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

    private final OrcamentoService orcamentoService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrcamentoResponse criar(@RequestBody @Valid OrcamentoRequest request,
                                   @AuthenticationPrincipal Jwt jwt) {
        return orcamentoService.criar(request, UUID.fromString(jwt.getSubject()));
    }

    @GetMapping
    public Page<OrcamentoResponse> listar(
            @PageableDefault(size = 20, sort = "criadoEm", direction = Sort.Direction.DESC) Pageable pageable) {
        return orcamentoService.listar(pageable);
    }

    @GetMapping("/{id}")
    public OrcamentoResponse buscar(@PathVariable UUID id) {
        return orcamentoService.buscar(id);
    }

    @PutMapping("/{id}")
    public OrcamentoResponse atualizar(@PathVariable UUID id,
                                       @RequestBody @Valid OrcamentoRequest request) {
        return orcamentoService.atualizar(id, request);
    }

    @PostMapping("/{id}/cancelar")
    public OrcamentoResponse cancelar(@PathVariable UUID id) {
        return orcamentoService.cancelar(id);
    }

    @PostMapping("/{id}/converter")
    @ResponseStatus(HttpStatus.CREATED)
    public VendaResponse converter(@PathVariable UUID id,
                                   @RequestBody @Valid ConversaoRequest request,
                                   @AuthenticationPrincipal Jwt jwt) {
        return orcamentoService.converter(id, request, UUID.fromString(jwt.getSubject()));
    }
}
