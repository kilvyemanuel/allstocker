package com.allstocker.finance.application.controllers;

import com.allstocker.finance.application.dtos.BaixaTituloRequest;
import com.allstocker.finance.application.dtos.BaixaTituloResponse;
import com.allstocker.finance.application.dtos.TituloResponse;
import com.allstocker.finance.application.services.FinanceiroService;
import com.allstocker.finance.domain.enums.StatusTitulo;
import com.allstocker.finance.domain.enums.TipoTitulo;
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
@RequestMapping("/titulos")
@RequiredArgsConstructor
public class TituloController {

    private final FinanceiroService financeiroService;

    @PostMapping("/{tituloId}/baixas")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole( 'FINANCEIRO')")
    public BaixaTituloResponse baixar(
            @PathVariable UUID tituloId,
            @Valid @RequestBody BaixaTituloRequest request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID usuarioId = UUID.fromString(jwt.getSubject());
        boolean admin = "ADMIN".equals(jwt.getClaimAsString("perfil"));

        return financeiroService.baixar(
                tituloId,
                request,
                usuarioId,
                admin
        );
    }

    @GetMapping
    @PreAuthorize("hasRole('FINANCEIRO')")
    public Page<TituloResponse> listar(
            @RequestParam(required = false) TipoTitulo tipo,
            @RequestParam(required = false) StatusTitulo status,
            @RequestParam(required = false) Boolean vencidos,
            Pageable pageable
    ) {
        return financeiroService.listarTitulos(
                tipo,
                status,
                vencidos,
                pageable
        );
    }

    @GetMapping("/{tituloId}")
    @PreAuthorize("hasRole('FINANCEIRO')")
    public TituloResponse buscar(@PathVariable UUID tituloId) {
        return financeiroService.buscarTitulo(tituloId);
    }
}