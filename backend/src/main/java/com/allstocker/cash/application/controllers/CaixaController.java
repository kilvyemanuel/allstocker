package com.allstocker.cash.application.controllers;

import com.allstocker.cash.application.dtos.AbrirCaixaRequest;
import com.allstocker.cash.application.dtos.CaixaResponse;
import com.allstocker.cash.application.services.CaixaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/caixas")
@RequiredArgsConstructor
public class CaixaController {
    private final CaixaService caixaService;

    @PreAuthorize("hasRole('CAIXA')")
    @PostMapping("/abrir")
    public ResponseEntity<CaixaResponse> abrir(@Valid @RequestBody AbrirCaixaRequest req,
                                              @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.status(HttpStatus.CREATED).body(caixaService.abrir(req, id(jwt)));
    }

    private UUID id(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
