package com.allstocker.report.application.controllers;

import com.allstocker.auth.domain.enums.Perfil;
import com.allstocker.report.application.dtos.PainelResponse;
import com.allstocker.report.application.services.PainelService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/relatorios")
@RequiredArgsConstructor
public class RelatorioController {
    private final PainelService painelService;

    @GetMapping("/painel")
    @PreAuthorize("isAuthenticated()")
    public PainelResponse painel(@AuthenticationPrincipal Jwt jwt) {
        return painelService.montarPainel(UUID.fromString(jwt.getSubject()),
                Perfil.valueOf(jwt.getClaimAsString("perfil")));
    }

    @GetMapping("/vendas.csv")
    @PreAuthorize("hasRole('FINANCEIRO')")
    public ResponseEntity<byte[]> vendasCsv(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate) {
        var arquivo = ContentDisposition.attachment()
                .filename("vendas-" + de + "-a-" + ate + ".csv")
                .build();

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, "text/csv;charset=UTF-8")
                .header(HttpHeaders.CONTENT_DISPOSITION, arquivo.toString())
                .body(painelService.exportarVendasCsv(de, ate));
    }
}
