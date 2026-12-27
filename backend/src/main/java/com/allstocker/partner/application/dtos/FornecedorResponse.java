package com.allstocker.partner.application.dtos;

import com.allstocker.partner.domain.entities.Fornecedor;

import java.util.UUID;

public record FornecedorResponse(UUID id, String nome, String documento, String telefone, String email, Boolean ativo) {
    public static FornecedorResponse from(Fornecedor fornecedor) {
        return new FornecedorResponse(fornecedor.getId(),
                fornecedor.getNome(),
                fornecedor.getDocumento(),
                fornecedor.getTelefone(),
                fornecedor.getEmail(),
                fornecedor.isAtivo()
        );
    }
}
