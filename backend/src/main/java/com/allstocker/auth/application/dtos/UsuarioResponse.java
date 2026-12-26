package com.allstocker.auth.application.dtos;

import com.allstocker.auth.domain.entities.Usuario;
import com.allstocker.auth.domain.enums.Perfil;

import java.util.UUID;

public record UsuarioResponse(
        UUID id,
        String nome,
        String email,
        Perfil perfil,
        boolean ativo
) {
    public static UsuarioResponse de(Usuario u) {
        return new UsuarioResponse(
                u.getId(), u.getNome(), u.getEmail(),
                u.getPerfil(), u.isAtivo()
        );
    }
}
