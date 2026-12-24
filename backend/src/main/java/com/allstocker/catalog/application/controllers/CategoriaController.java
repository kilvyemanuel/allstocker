package com.allstocker.catalog.application.controllers;

import com.allstocker.catalog.application.dtos.CategoriaRequest;
import com.allstocker.catalog.application.dtos.CategoriaResponse;
import com.allstocker.catalog.application.services.CategoriaService;
import com.allstocker.catalog.infrastructure.repositories.CategoriaRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RequiredArgsConstructor
@RestController
@RequestMapping("/categorias")
public class CategoriaController {
    private final CategoriaRepository categoriaRepository;
    private final CategoriaService categoriaService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CategoriaResponse criarConta(@RequestBody @Valid CategoriaRequest categoriaRequest){
        return categoriaService.criarCategoria(categoriaRequest);
    }

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public List<CategoriaResponse> listarCategorias(){
        return categoriaService.listarCategorias();
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public CategoriaResponse atualizarCategoria(@PathVariable UUID id, @RequestBody @Valid CategoriaRequest categoriaRequest){
        return categoriaService.atualizarCategoria(id, categoriaRequest);
    }

}
