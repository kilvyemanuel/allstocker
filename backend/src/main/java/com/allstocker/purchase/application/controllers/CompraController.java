package com.allstocker.purchase.application.controllers;

import com.allstocker.purchase.application.dtos.CompraRequest;
import com.allstocker.purchase.application.dtos.CompraResponse;
import com.allstocker.purchase.application.services.CompraService;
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
@RequestMapping("/compras")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ESTOQUISTA')")
public class CompraController {

    private final CompraService compraService;

    @GetMapping
    public Page<CompraResponse> listar(Pageable pageable) {
        return compraService.listar(pageable);
    }

    @GetMapping("/{id}")
    public CompraResponse buscar(@PathVariable UUID id) {
        return compraService.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CompraResponse registrar(
            @Valid @RequestBody CompraRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID usuarioId = UUID.fromString(jwt.getSubject());
        return compraService.registrar(request, usuarioId);
    }

    @PostMapping("/{id}/cancelar")
    public CompraResponse cancelar(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt
    ) {
        return compraService.cancelar(id, UUID.fromString(jwt.getSubject()));
    }
}
