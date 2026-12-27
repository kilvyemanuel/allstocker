package com.allstocker.partner.application.dtos;

import com.allstocker.partner.domain.entities.Cliente;

import java.util.UUID;

public record ClienteResponse(UUID id, String nome, String documento, String telefone, String email, Boolean ativo) {


    public static ClienteResponse from(Cliente cliente){
        return new ClienteResponse(cliente.getId(),
                cliente.getNome(),
                cliente.getDocumento(),
                cliente.getTelefone(),
                cliente.getEmail(),
                cliente.isAtivo()
        );
    }
}
