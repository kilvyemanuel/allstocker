package com.allstocker.inventory.application.controllers;

import com.allstocker.inventory.application.dtos.AjusteRequest;
import com.allstocker.inventory.application.dtos.MovimentacaoResponse;
import com.allstocker.inventory.application.services.EstoqueService;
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

    @GetMapping("/movimentacoes")
    public Page<MovimentacaoResponse> extrato(@RequestParam UUID produtoId,
                                              @RequestParam(defaultValue = "0") @Min(0) int page) {
        var ordem = Sort.by(Sort.Direction.DESC, "criadoEm", "id");
        return estoqueService.extrato(produtoId, PageRequest.of(page, 10, ordem));
    }
}
