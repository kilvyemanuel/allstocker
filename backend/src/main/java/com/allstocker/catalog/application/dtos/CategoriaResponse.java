package com.allstocker.catalog.application.dtos;

import com.allstocker.catalog.domain.entities.Categoria;

import java.util.UUID;

public record CategoriaResponse(UUID id, String nome) {
    public static CategoriaResponse from(Categoria categoria) {
        return new CategoriaResponse(
                categoria.getId(),
                categoria.getNome()
        );
    }
}
