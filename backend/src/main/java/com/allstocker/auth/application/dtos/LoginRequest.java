package com.allstocker.auth.application.dtos;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "O email é obrigatório")
        @Email(message = "O email precisa ser válido")
        String email,

        @NotBlank(message = "A senha é obrigatória")
        String senha
) {}
