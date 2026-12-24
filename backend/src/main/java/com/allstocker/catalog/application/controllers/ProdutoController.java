package com.allstocker.catalog.application.controllers;

import com.allstocker.catalog.application.dtos.ProdutoRequest;
import com.allstocker.catalog.application.dtos.ProdutoResponse;
import com.allstocker.catalog.application.services.ProdutoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RequiredArgsConstructor
@RestController
@RequestMapping("/produtos")
public class ProdutoController {

    private final ProdutoService produtoService;

    @PreAuthorize("hasRole('ESTOQUISTA')")
    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public Page<ProdutoResponse> listar(
            @RequestParam(required = false) String busca,
            @RequestParam(required = false) UUID categoriaId,
            @PageableDefault(size = 20, sort = "nome") Pageable pageable
    ) {
        return produtoService.listar(busca, categoriaId, pageable);
    }

    @PreAuthorize("hasRole('ESTOQUISTA')")
    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public ProdutoResponse buscar(@PathVariable UUID id) {
        return produtoService.buscar(id);
    }

    @PreAuthorize("hasRole('ESTOQUISTA')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProdutoResponse criar(@RequestBody @Valid ProdutoRequest request) {
        return produtoService.criar(request);
    }

    @PreAuthorize("hasRole('ESTOQUISTA')")
    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public ProdutoResponse atualizar(
            @PathVariable UUID id,
            @RequestBody @Valid ProdutoRequest request
    ) {
        return produtoService.atualizar(id, request);
    }
}
