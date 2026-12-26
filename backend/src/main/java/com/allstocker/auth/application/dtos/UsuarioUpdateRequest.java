package com.allstocker.auth.application.dtos;

import com.allstocker.auth.domain.enums.Perfil;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UsuarioUpdateRequest(
        @NotBlank @Size(max = 120) String nome,
        @NotBlank @Size(max = 160) @Email String email,
        @NotNull Perfil perfil,
        @NotNull Boolean ativo
) {}
