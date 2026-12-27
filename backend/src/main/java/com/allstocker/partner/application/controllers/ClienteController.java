package com.allstocker.partner.application.controllers;

import com.allstocker.partner.application.dtos.ClienteRequest;
import com.allstocker.partner.application.dtos.ClienteResponse;
import com.allstocker.partner.application.services.ClienteService;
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
@RequestMapping("/clientes")
public class ClienteController {

    private final ClienteService clienteService;

    @PreAuthorize("hasRole('VENDEDOR') || hasRole('CAIXA')")
    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public Page<ClienteResponse> listar(Pageable pageable) {
        return clienteService.listar(pageable);
    }

    @PreAuthorize("hasRole('VENDEDOR') || hasRole('CAIXA')")
    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public ClienteResponse buscar(@PathVariable UUID id) {
        return clienteService.buscar(id);
    }

    @PreAuthorize("hasRole('VENDEDOR') || hasRole('CAIXA')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ClienteResponse criar(@RequestBody @Valid ClienteRequest request) {
        return clienteService.criar(request);
    }

    @PreAuthorize("hasRole('VENDEDOR') || hasRole('CAIXA')")
    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public ClienteResponse atualizar(@PathVariable UUID id,
                                     @RequestBody @Valid ClienteRequest request) {
        return clienteService.atualizar(id, request);
    }
}
