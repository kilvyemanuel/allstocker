package com.allstocker.partner.application.dtos;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record FornecedorRequest(@NotBlank @Size(max = 150) String nome,
                                @NotBlank @Size(max = 14) String documento,
                                @NotBlank @Size(max = 20) String telefone,
                                @NotBlank @Size(max = 150) @Email String email,
                                boolean ativo) {
}
