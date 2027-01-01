package com.allstocker.sales.application.controllers;

import com.allstocker.sales.application.dtos.VendaRequest;
import com.allstocker.sales.application.dtos.VendaResponse;
import com.allstocker.sales.application.services.VendaService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/vendas")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('VENDEDOR', 'CAIXA')")
public class VendaController {
    private final VendaService vendaService;

    @PostMapping
    public ResponseEntity<VendaResponse> confirmar(@Valid @RequestBody VendaRequest req,
                                                   @AuthenticationPrincipal Jwt jwt) {
        var venda = vendaService.confirmar(req, UUID.fromString(jwt.getSubject()),
                "ADMIN".equals(jwt.getClaimAsString("perfil")));

        return ResponseEntity.status(HttpStatus.CREATED).body(venda);
    }

    @GetMapping
    public Page<VendaResponse> listar(@RequestParam(defaultValue = "0") @Min(0) int page) {
        var ordem = Sort.by(Sort.Direction.DESC, "criadoEm", "id");
        return vendaService.listar(PageRequest.of(page, 10, ordem));
    }

    @GetMapping("/{vendaId}")
    public VendaResponse buscar(@PathVariable UUID vendaId) {
        return vendaService.buscar(vendaId);
    }

    @PostMapping("/{vendaId}/cancelar")
    @PreAuthorize("hasRole('ADMIN')")
    public VendaResponse cancelar(@PathVariable UUID vendaId, @AuthenticationPrincipal Jwt jwt) {
        return vendaService.cancelar(vendaId, UUID.fromString(jwt.getSubject()));
    }
}
