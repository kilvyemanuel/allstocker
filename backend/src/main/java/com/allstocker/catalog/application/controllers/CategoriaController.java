package com.allstocker.catalog.application.controllers;

import com.allstocker.catalog.application.dtos.CategoriaRequest;
import com.allstocker.catalog.application.dtos.CategoriaResponse;
import com.allstocker.catalog.application.services.CategoriaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RequiredArgsConstructor
@RestController
@RequestMapping("/categorias")
public class CategoriaController {

    private final CategoriaService categoriaService;

    @PreAuthorize("hasRole('ESTOQUISTA')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CategoriaResponse criarCategoria(@RequestBody @Valid CategoriaRequest categoriaRequest){
        return categoriaService.criarCategoria(categoriaRequest);
    }

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public List<CategoriaResponse> listarCategorias(){
        return categoriaService.listarCategorias();
    }

    @PreAuthorize("hasRole('ESTOQUISTA')")
    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public CategoriaResponse atualizarCategoria(@PathVariable UUID id,
                                                @RequestBody @Valid CategoriaRequest categoriaRequest){
        return categoriaService.atualizarCategoria(id, categoriaRequest);
    }
}
