package com.allstocker.inventory.application.controllers;

import com.allstocker.inventory.application.dtos.AjusteRequest;
import com.allstocker.inventory.application.dtos.MovimentacaoResponse;
import com.allstocker.inventory.application.services.EstoqueService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/estoque")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ESTOQUISTA')")
public class EstoqueController {
    private final EstoqueService estoqueService;

    @PostMapping("/ajustes")
    public ResponseEntity<MovimentacaoResponse> ajustar(@Valid @RequestBody AjusteRequest req,
                                                        @AuthenticationPrincipal Jwt jwt) {
        var movimentacao = estoqueService.ajustar(req, UUID.fromString(jwt.getSubject()));
        return ResponseEntity.status(HttpStatus.CREATED).body(movimentacao);
    }
}
