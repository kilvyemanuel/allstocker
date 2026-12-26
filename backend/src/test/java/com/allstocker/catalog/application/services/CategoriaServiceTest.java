package com.allstocker.catalog.application.services;

import com.allstocker.catalog.application.dtos.CategoriaRequest;
import com.allstocker.catalog.application.dtos.CategoriaResponse;
import com.allstocker.catalog.domain.entities.Categoria;
import com.allstocker.catalog.infrastructure.repositories.CategoriaRepository;
import com.allstocker.shared.exception.ConflitoException;
import com.allstocker.shared.exception.NaoEncontradoException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CategoriaServiceTest {

    @Mock
    CategoriaRepository repository;

    @InjectMocks
    CategoriaService service;

    private final UUID id = UUID.randomUUID();

    private Categoria categoria(String nome) {
        Categoria c = new Categoria();
        c.setId(id);
        c.setNome(nome);
        return c;
    }

    @Test
    void criarDeveSalvarComNomeSemEspacos() {
        when(repository.save(any(Categoria.class))).thenAnswer(inv -> {
            Categoria c = inv.getArgument(0);
            c.setId(id);
            return c;
        });

        CategoriaResponse response = service.criarCategoria(new CategoriaRequest("  Bebidas  "));

        assertEquals(id, response.id());
        assertEquals("Bebidas", response.nome());
        verify(repository).save(any(Categoria.class));
    }

    @Test
    void criarDeveRecusarNomeDuplicado() {
        when(repository.existsByNomeIgnoreCase("Bebidas")).thenReturn(true);

        assertThrows(ConflitoException.class,
                () -> service.criarCategoria(new CategoriaRequest("Bebidas")));
        verify(repository, never()).save(any());
    }

    @Test
    void listarDeveConverterAsCategorias() {
        when(repository.findAll()).thenReturn(List.of(categoria("Bebidas")));

        List<CategoriaResponse> lista = service.listarCategorias();

        assertEquals(1, lista.size());
        assertEquals("Bebidas", lista.get(0).nome());
    }

    @Test
    void atualizarDeveSalvarNovoNome() {
        Categoria existente = categoria("Antigo");
        when(repository.findById(id)).thenReturn(Optional.of(existente));
        when(repository.save(existente)).thenReturn(existente);

        CategoriaResponse response = service.atualizarCategoria(id, new CategoriaRequest(" Novo "));

        assertEquals("Novo", response.nome());
        verify(repository).save(existente);
    }

    @Test
    void atualizarDeveRecusarNomeDeOutraCategoria() {
        when(repository.findById(id)).thenReturn(Optional.of(categoria("Antigo")));
        when(repository.existsByNomeIgnoreCaseAndIdNot("Bebidas", id)).thenReturn(true);

        assertThrows(ConflitoException.class,
                () -> service.atualizarCategoria(id, new CategoriaRequest("Bebidas")));
        verify(repository, never()).save(any());
    }

    @Test
    void atualizarDeveFalharSeNaoExistir() {
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThrows(NaoEncontradoException.class,
                () -> service.atualizarCategoria(id, new CategoriaRequest("Novo")));
        verify(repository, never()).save(any());
    }

    @Test
    void buscarEntidadeDeveRetornarCategoria() {
        Categoria existente = categoria("Bebidas");
        when(repository.findById(id)).thenReturn(Optional.of(existente));

        assertSame(existente, service.buscarEntidade(id));
    }

    @Test
    void buscarEntidadeDeveFalharSeNaoExistir() {
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThrows(NaoEncontradoException.class, () -> service.buscarEntidade(id));
    }
}