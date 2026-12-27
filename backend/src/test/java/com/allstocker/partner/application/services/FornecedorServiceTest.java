package com.allstocker.partner.application.services;

import com.allstocker.partner.application.dtos.FornecedorRequest;
import com.allstocker.partner.application.dtos.FornecedorResponse;
import com.allstocker.partner.domain.entities.Fornecedor;
import com.allstocker.partner.infrastructure.repositories.FornecedorRepository;
import com.allstocker.shared.exception.ConflitoException;
import com.allstocker.shared.exception.NaoEncontradoException;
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
        fornecedor.setDocumento("12345678000190");
        fornecedor.setTelefone("999999999");
        fornecedor.setEmail("contato@fornecedor.com");
        fornecedor.setAtivo(true);
    }

    @Test
    void listar_deveRetornarPaginaDeFornecedores() {
        var pageable = PageRequest.of(0, 10);
        when(fornecedorRepository.findAll(pageable))
                .thenReturn(new PageImpl<>(List.of(fornecedor)));

        Page<FornecedorResponse> resultado =
                fornecedorService.listar(pageable);

        assertEquals(1, resultado.getTotalElements());
        assertEquals(
                "Fornecedor Um",
                resultado.getContent().get(0).nome()
        );
    }

    @Test
    void buscar_quandoExiste_deveRetornarFornecedor() {
        when(fornecedorRepository.findById(id))
                .thenReturn(Optional.of(fornecedor));

        FornecedorResponse resultado = fornecedorService.buscar(id);

        assertEquals(id, resultado.id());
        assertEquals("Fornecedor Um", resultado.nome());
    }

    @Test
    void buscar_quandoNaoExiste_deveLancar404() {
        when(fornecedorRepository.findById(id))
                .thenReturn(Optional.empty());

        assertThrows(
                NaoEncontradoException.class,
                () -> fornecedorService.buscar(id)
        );
    }

    @Test
    void criarSemAtivo_deveSalvarComoAtivo() {
        FornecedorRequest request = new FornecedorRequest(
                "Fornecedor Um",
                "12.345.678/0001-90",
                "999999999",
                "contato@fornecedor.com",
                null
        );

        when(fornecedorRepository.existsByDocumento("12345678000190"))
                .thenReturn(false);
        when(fornecedorRepository.save(any(Fornecedor.class)))
                .thenAnswer(invocacao -> {
                    Fornecedor salvo = invocacao.getArgument(0);
                    salvo.setId(id);
                    return salvo;
                });

        FornecedorResponse resultado = fornecedorService.criar(request);

        assertTrue(resultado.ativo());

        ArgumentCaptor<Fornecedor> captor =
                ArgumentCaptor.forClass(Fornecedor.class);
        verify(fornecedorRepository).save(captor.capture());
        assertEquals("12345678000190", captor.getValue().getDocumento());
        assertTrue(captor.getValue().isAtivo());
    }

    @Test
    void criarComDocumentoDuplicado_deveLancarConflito() {
        FornecedorRequest request = new FornecedorRequest(
                "Fornecedor Um",
                "12345678000190",
                "999999999",
                "contato@fornecedor.com",
                true
        );

        when(fornecedorRepository.existsByDocumento(request.documento()))
                .thenReturn(true);

        assertThrows(
                ConflitoException.class,
                () -> fornecedorService.criar(request)
        );

        verify(fornecedorRepository, never()).save(any(Fornecedor.class));
    }

    @Test
    void atualizarSemAtivo_devePreservarEstadoAtual() {
        fornecedor.setAtivo(false);

        FornecedorRequest request = new FornecedorRequest(
                "Fornecedor Atualizado",
                "12.345.678/0001-90",
                "988888888",
                "atualizado@fornecedor.com",
                null
        );

        when(fornecedorRepository.findById(id))
                .thenReturn(Optional.of(fornecedor));
        when(fornecedorRepository.existsByDocumentoAndIdNot(
                request.documento(), id
        )).thenReturn(false);
        when(fornecedorRepository.save(any(Fornecedor.class)))
                .thenAnswer(invocacao -> invocacao.getArgument(0));

        FornecedorResponse resultado =
                fornecedorService.atualizar(id, request);

        assertEquals(id, resultado.id());
        assertEquals("Fornecedor Atualizado", resultado.nome());
        assertFalse(resultado.ativo());
    }

    @Test
    void atualizarComDocumentoDeOutroFornecedor_deveLancarConflito() {
        FornecedorRequest request = new FornecedorRequest(
                "Fornecedor Novo",
                "98765432000100",
                "988888888",
                "novo@fornecedor.com",
                true
        );

        when(fornecedorRepository.findById(id))
                .thenReturn(Optional.of(fornecedor));
        when(fornecedorRepository.existsByDocumentoAndIdNot(
                request.documento(), id
        )).thenReturn(true);

        assertThrows(
                ConflitoException.class,
                () -> fornecedorService.atualizar(id, request)
        );

        verify(fornecedorRepository, never()).save(any(Fornecedor.class));
    }

    @Test
    void desativar_deveSalvarFornecedorInativo() {
        when(fornecedorRepository.findById(id))
                .thenReturn(Optional.of(fornecedor));
        when(fornecedorRepository.save(any(Fornecedor.class)))
                .thenAnswer(invocacao -> invocacao.getArgument(0));

        fornecedorService.desativar(id);

        assertFalse(fornecedor.isAtivo());
        verify(fornecedorRepository).save(fornecedor);
    }
}