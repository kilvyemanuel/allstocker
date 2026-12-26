package com.allstocker.catalog.application.services;


import com.allstocker.catalog.application.dtos.CategoriaRequest;
import com.allstocker.catalog.application.dtos.CategoriaResponse;
import com.allstocker.catalog.domain.entities.Categoria;
import com.allstocker.catalog.infrastructure.repositories.CategoriaRepository;
import com.allstocker.shared.exception.ConflitoException;
import com.allstocker.shared.exception.NaoEncontradoException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@RequiredArgsConstructor
@Service
public class CategoriaService {
    private final CategoriaRepository categoriaRepository;

    public CategoriaResponse criarCategoria(CategoriaRequest categoriaRequest){
        String nomeNormalizado = categoriaRequest.nome().trim();

        if (categoriaRepository.existsByNomeIgnoreCase(nomeNormalizado)) {
            throw new ConflitoException("Já existe uma categoria com esse nome");
        }

        Categoria categoria = new Categoria();
        categoria.setNome(nomeNormalizado);

        Categoria salva = categoriaRepository.save(categoria);
        return CategoriaResponse.from(salva);
    }

    public List<CategoriaResponse> listarCategorias(){
        return categoriaRepository.findAll().stream()
                .map(CategoriaResponse::from)
                .toList();
    }

    public CategoriaResponse atualizarCategoria(UUID id, CategoriaRequest categoriaRequest){
        Categoria categoria = categoriaRepository.findById(id)
                .orElseThrow(() -> new NaoEncontradoException("Categoria não encontrada"));

        String nomeNormalizado = categoriaRequest.nome().trim();

        if (categoriaRepository.existsByNomeIgnoreCaseAndIdNot(nomeNormalizado, id)) {
            throw new ConflitoException("Já existe outra categoria com esse nome");
        }

        categoria.setNome(nomeNormalizado);
        Categoria salva = categoriaRepository.save(categoria);
        return CategoriaResponse.from(salva);
    }

    public Categoria buscarEntidade(UUID id){
        return categoriaRepository.findById(id).orElseThrow(() -> new NaoEncontradoException("Categoria não encontrada"));

    }
}
