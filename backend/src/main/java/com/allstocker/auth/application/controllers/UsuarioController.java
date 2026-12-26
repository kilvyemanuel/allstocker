package com.allstocker.auth.application.controllers;

import com.allstocker.auth.application.dtos.UsuarioRequest;
import com.allstocker.auth.application.dtos.UsuarioResponse;
import com.allstocker.auth.application.dtos.UsuarioUpdateRequest;
import com.allstocker.auth.application.services.UsuarioService;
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
@RequestMapping("/usuarios")
@RequiredArgsConstructor
public class UsuarioController {
    private final UsuarioService usuarioService;

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<UsuarioResponse> criarUsuario(@Valid @RequestBody UsuarioRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(usuarioService.criarUsuario(req));
    }

    @GetMapping("/me")
    public UsuarioResponse me(@AuthenticationPrincipal Jwt jwt) {
        return usuarioService.buscarUsuario(UUID.fromString(jwt.getSubject()));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public Page<UsuarioResponse> listarUsuarios(@RequestParam(defaultValue = "0") @Min(0) int page) {
        var pageable = PageRequest.of(page, 10, Sort.by("nome", "id"));
        return usuarioService.listarUsuarios(pageable);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/{id}")
    public UsuarioResponse buscarUsuario(@PathVariable UUID id) {
        return usuarioService.buscarUsuario(id);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{id}")
    public UsuarioResponse atualizarUsuario(@PathVariable UUID id,
                                            @Valid @RequestBody UsuarioUpdateRequest req,
                                            @AuthenticationPrincipal Jwt jwt) {
        return usuarioService.atualizarUsuario(id, req, UUID.fromString(jwt.getSubject()));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> desativarUsuario(@PathVariable UUID id,
                                                 @AuthenticationPrincipal Jwt jwt) {
        usuarioService.desativarUsuario(id, UUID.fromString(jwt.getSubject()));
        return ResponseEntity.noContent().build();
    }
}
