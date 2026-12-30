package com.allstocker.cash.application.controllers;

import com.allstocker.cash.application.dtos.AbrirCaixaRequest;
import com.allstocker.cash.application.dtos.CaixaResponse;
import com.allstocker.cash.application.dtos.FecharCaixaRequest;
import com.allstocker.cash.application.dtos.MovimentoRequest;
import com.allstocker.cash.application.services.CaixaService;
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

    @GetMapping("/{caixaId}")
    @PreAuthorize("hasAnyRole('CAIXA', 'FINANCEIRO')")
    public CaixaResponse buscar(@PathVariable UUID caixaId, @AuthenticationPrincipal Jwt jwt) {
        return caixaService.buscar(caixaId, id(jwt), veTodos(jwt));
    }

    @PreAuthorize("hasRole('CAIXA')")
    @PostMapping("/{caixaId}/movimentos")
    public ResponseEntity<CaixaResponse> movimentar(@PathVariable UUID caixaId,
                                                    @Valid @RequestBody MovimentoRequest req,
                                                    @AuthenticationPrincipal Jwt jwt) {
        var resposta = caixaService.movimentar(caixaId, req, id(jwt), veTodos(jwt));
        return ResponseEntity.status(HttpStatus.CREATED).body(resposta);
    }

    @PreAuthorize("hasRole('CAIXA')")
    @PostMapping("/{caixaId}/fechar")
    public CaixaResponse fechar(@PathVariable UUID caixaId,
                                @Valid @RequestBody FecharCaixaRequest req,
                                @AuthenticationPrincipal Jwt jwt) {
        return caixaService.fechar(caixaId, req, id(jwt), veTodos(jwt));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('CAIXA', 'FINANCEIRO')")
    public Page<CaixaResponse> listar(@RequestParam(defaultValue = "0") @Min(0) int page,
                                      @AuthenticationPrincipal Jwt jwt) {
        var ordem = Sort.by(Sort.Direction.DESC, "abertoEm", "id");
        return caixaService.listar(id(jwt), veTodos(jwt), PageRequest.of(page, 10, ordem));
    }

    private UUID id(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }

    private boolean veTodos(Jwt jwt) {
        return "ADMIN".equals(jwt.getClaimAsString("perfil")) ||
                "FINANCEIRO".equals(jwt.getClaimAsString("perfil"));
    }
}
