package com.allstocker.partner.application.controllers;

import com.allstocker.partner.application.dtos.FornecedorRequest;
import com.allstocker.partner.application.dtos.FornecedorResponse;
import com.allstocker.partner.application.services.FornecedorService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RequiredArgsConstructor
@RestController
@RequestMapping("/fornecedores")
public class FornecedorController {

    private final FornecedorService fornecedorService;

    @PreAuthorize("hasRole('ESTOQUISTA') || hasRole('FINANCEIRO')")
    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public Page<FornecedorResponse> listar(Pageable pageable) {
        return fornecedorService.listar(pageable);
    }

    @PreAuthorize("hasRole('ESTOQUISTA') || hasRole('FINANCEIRO')")
    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public FornecedorResponse buscar(@PathVariable UUID id) {
        return fornecedorService.buscar(id);
    }

    @PreAuthorize("hasRole('ESTOQUISTA') || hasRole('FINANCEIRO')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FornecedorResponse criar(@RequestBody @Valid FornecedorRequest request) {
        return fornecedorService.criar(request);
    }

    @PreAuthorize("hasRole('ESTOQUISTA') || hasRole('FINANCEIRO')")
    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public FornecedorResponse atualizar(@PathVariable UUID id,
                                     @RequestBody @Valid FornecedorRequest request) {
        return fornecedorService.atualizar(id, request);
    }
}
