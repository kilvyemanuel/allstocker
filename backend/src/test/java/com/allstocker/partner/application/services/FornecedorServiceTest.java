package com.allstocker.partner.application.services;

import com.allstocker.partner.application.dtos.FornecedorRequest;
import com.allstocker.partner.application.dtos.FornecedorResponse;
import com.allstocker.partner.domain.entities.Fornecedor;
import com.allstocker.partner.infrastructure.repositories.FornecedorRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FornecedorServiceTest {

    @Mock
    private FornecedorRepository fornecedorRepository;

    @InjectMocks
    private FornecedorService fornecedorService;

    private UUID id;
    private Fornecedor fornecedor;

    @BeforeEach
    void setUp() {
        id = UUID.randomUUID();

        fornecedor = new Fornecedor();
        fornecedor.setId(id);
        fornecedor.setNome("Fornecedor Um");
        fornecedor.setDocumento("12345678901");
        fornecedor.setTelefone("999999999");
        fornecedor.setEmail("contato@fornecedor.com");
        fornecedor.setAtivo(true);
    }

    @Test
    void listar_deveRetornarPaginaDeFornecedores() {
        var pageable = PageRequest.of(0, 10);
        Page<Fornecedor> pagina = new PageImpl<>(List.of(fornecedor));

        when(fornecedorRepository.findAll(pageable)).thenReturn(pagina);

        Page<FornecedorResponse> resultado =
                fornecedorService.listar(pageable);

        assertEquals(1, resultado.getTotalElements());
        assertEquals(
                "Fornecedor Um",
                resultado.getContent().get(0).nome()
        );
    }

    @Test
    void buscar_quandoFornecedorExiste_deveRetornarResponse() {
        when(fornecedorRepository.findById(id))
                .thenReturn(Optional.of(fornecedor));

        FornecedorResponse resultado = fornecedorService.buscar(id);

        assertEquals(id, resultado.id());
        assertEquals("Fornecedor Um", resultado.nome());
    }

    @Test
    void buscar_quandoFornecedorNaoExiste_deveRetornar404() {
        when(fornecedorRepository.findById(id))
                .thenReturn(Optional.empty());

        ResponseStatusException erro = assertThrows(
                ResponseStatusException.class,
                () -> fornecedorService.buscar(id)
        );

        assertEquals(HttpStatus.NOT_FOUND, erro.getStatusCode());
    }

    @Test
    void criar_quandoDocumentoEstaLivre_deveSalvarFornecedor() {
        FornecedorRequest request = new FornecedorRequest(
                "Fornecedor Um",
                "12345678901",
                "999999999",
                "contato@fornecedor.com",
                true
        );

        when(fornecedorRepository.existsByDocumento(request.documento()))
                .thenReturn(false);
        when(fornecedorRepository.save(any(Fornecedor.class)))
                .thenAnswer(invocacao -> {
                    Fornecedor salvo = invocacao.getArgument(0);
                    salvo.setId(id);
                    return salvo;
                });

        FornecedorResponse resultado = fornecedorService.criar(request);

        assertEquals(id, resultado.id());
        assertEquals("Fornecedor Um", resultado.nome());

        ArgumentCaptor<Fornecedor> captor =
                ArgumentCaptor.forClass(Fornecedor.class);
        verify(fornecedorRepository).save(captor.capture());
        assertEquals("12345678901", captor.getValue().getDocumento());
    }

    @Test
    void criar_quandoDocumentoJaExiste_deveRetornar409() {
        FornecedorRequest request = new FornecedorRequest(
                "Fornecedor Um",
                "12345678901",
                "999999999",
                "contato@fornecedor.com",
                true
        );

        when(fornecedorRepository.existsByDocumento(request.documento()))
                .thenReturn(true);

        ResponseStatusException erro = assertThrows(
                ResponseStatusException.class,
                () -> fornecedorService.criar(request)
        );

        assertEquals(HttpStatus.CONFLICT, erro.getStatusCode());
        verify(fornecedorRepository, never()).save(any(Fornecedor.class));
    }

    @Test
    void atualizar_quandoDocumentoPertenceOutroFornecedor_deveRetornar409() {
        FornecedorRequest request = new FornecedorRequest(
                "Fornecedor Novo",
                "11111111111",
                "988888888",
                "novo@fornecedor.com",
                true
        );

        when(fornecedorRepository.findById(id))
                .thenReturn(Optional.of(fornecedor));
        when(fornecedorRepository.existsByDocumentoAndIdNot(
                request.documento(),
                id
        )).thenReturn(true);

        ResponseStatusException erro = assertThrows(
                ResponseStatusException.class,
                () -> fornecedorService.atualizar(id, request)
        );

        assertEquals(HttpStatus.CONFLICT, erro.getStatusCode());
        verify(fornecedorRepository, never()).save(any(Fornecedor.class));
    }

    @Test
    void atualizar_deveAlterarFornecedorExistente() {
        FornecedorRequest request = new FornecedorRequest(
                "Fornecedor Atualizado",
                "12345678901",
                "988888888",
                "atualizado@fornecedor.com",
                true
        );

        when(fornecedorRepository.findById(id))
                .thenReturn(Optional.of(fornecedor));
        when(fornecedorRepository.existsByDocumentoAndIdNot(
                request.documento(),
                id
        )).thenReturn(false);
        when(fornecedorRepository.save(any(Fornecedor.class)))
                .thenAnswer(invocacao -> invocacao.getArgument(0));

        FornecedorResponse resultado =
                fornecedorService.atualizar(id, request);

        assertEquals(id, resultado.id());
        assertEquals("Fornecedor Atualizado", resultado.nome());
        assertEquals("atualizado@fornecedor.com", resultado.email());

        ArgumentCaptor<Fornecedor> captor =
                ArgumentCaptor.forClass(Fornecedor.class);
        verify(fornecedorRepository).save(captor.capture());
        assertEquals(id, captor.getValue().getId());
    }

    @Test
    void desativar_deveSalvarFornecedorComoInativo() {
        when(fornecedorRepository.findById(id))
                .thenReturn(Optional.of(fornecedor));
        when(fornecedorRepository.save(any(Fornecedor.class)))
                .thenAnswer(invocacao -> invocacao.getArgument(0));

        fornecedorService.desativar(id);

        assertFalse(fornecedor.isAtivo());
        verify(fornecedorRepository).save(fornecedor);
    }
}