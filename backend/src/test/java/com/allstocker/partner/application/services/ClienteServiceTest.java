package com.allstocker.partner.application.services;

import com.allstocker.partner.application.dtos.ClienteRequest;
import com.allstocker.partner.application.dtos.ClienteResponse;
import com.allstocker.partner.domain.entities.Cliente;
import com.allstocker.partner.infrastructure.repositories.ClienteRepository;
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
class ClienteServiceTest {

    @Mock
    private ClienteRepository clienteRepository;

    @InjectMocks
    private ClienteService clienteService;

    private UUID id;
    private Cliente cliente;

    @BeforeEach
    void setUp() {
        id = UUID.randomUUID();

        cliente = new Cliente();
        cliente.setId(id);
        cliente.setNome("Ana Silva");
        cliente.setDocumento("12345678901");
        cliente.setTelefone("999999999");
        cliente.setEmail("ana@email.com");
        cliente.setAtivo(true);
    }

    @Test
    void listar_deveRetornarPaginaDeClientes() {
        var pageable = PageRequest.of(0, 10);
        when(clienteRepository.findAll(pageable))
                .thenReturn(new PageImpl<>(List.of(cliente)));

        Page<ClienteResponse> resultado = clienteService.listar(pageable);

        assertEquals(1, resultado.getTotalElements());
        assertEquals("Ana Silva", resultado.getContent().get(0).nome());
    }

    @Test
    void buscar_quandoExiste_deveRetornarCliente() {
        when(clienteRepository.findById(id)).thenReturn(Optional.of(cliente));

        ClienteResponse resultado = clienteService.buscar(id);

        assertEquals(id, resultado.id());
        assertEquals("Ana Silva", resultado.nome());
    }

    @Test
    void buscar_quandoNaoExiste_deveLancar404() {
        when(clienteRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(
                NaoEncontradoException.class,
                () -> clienteService.buscar(id)
        );
    }

    @Test
    void criarSemAtivo_deveSalvarComoAtivo() {
        ClienteRequest request = new ClienteRequest(
                "Ana Silva",
                "123.456.789-01",
                "999999999",
                "ana@email.com",
                null
        );

        when(clienteRepository.existsByDocumento("12345678901"))
                .thenReturn(false);
        when(clienteRepository.save(any(Cliente.class)))
                .thenAnswer(invocacao -> {
                    Cliente salvo = invocacao.getArgument(0);
                    salvo.setId(id);
                    return salvo;
                });

        ClienteResponse resultado = clienteService.criar(request);

        assertTrue(resultado.ativo());

        ArgumentCaptor<Cliente> captor = ArgumentCaptor.forClass(Cliente.class);
        verify(clienteRepository).save(captor.capture());
        assertEquals("12345678901", captor.getValue().getDocumento());
        assertTrue(captor.getValue().isAtivo());
    }

    @Test
    void criarComDocumentoDuplicado_deveLancarConflito() {
        ClienteRequest request = new ClienteRequest(
                "Ana Silva",
                "12345678901",
                "999999999",
                "ana@email.com",
                true
        );

        when(clienteRepository.existsByDocumento(request.documento()))
                .thenReturn(true);

        assertThrows(
                ConflitoException.class,
                () -> clienteService.criar(request)
        );

        verify(clienteRepository, never()).save(any(Cliente.class));
    }

    @Test
    void atualizarSemAtivo_devePreservarEstadoAtual() {
        cliente.setAtivo(false);

        ClienteRequest request = new ClienteRequest(
                "Ana Souza",
                "123.456.789-01",
                "988888888",
                "ana.souza@email.com",
                null
        );

        when(clienteRepository.findById(id)).thenReturn(Optional.of(cliente));
        when(clienteRepository.existsByDocumentoAndIdNot(
                request.documento(), id
        )).thenReturn(false);
        when(clienteRepository.save(any(Cliente.class)))
                .thenAnswer(invocacao -> invocacao.getArgument(0));

        ClienteResponse resultado = clienteService.atualizar(id, request);

        assertEquals(id, resultado.id());
        assertEquals("Ana Souza", resultado.nome());
        assertFalse(resultado.ativo());
    }

    @Test
    void atualizarComDocumentoDeOutroCliente_deveLancarConflito() {
        ClienteRequest request = new ClienteRequest(
                "Ana Souza",
                "98765432100",
                "988888888",
                "ana@email.com",
                true
        );

        when(clienteRepository.findById(id)).thenReturn(Optional.of(cliente));
        when(clienteRepository.existsByDocumentoAndIdNot(
                request.documento(), id
        )).thenReturn(true);

        assertThrows(
                ConflitoException.class,
                () -> clienteService.atualizar(id, request)
        );

        verify(clienteRepository, never()).save(any(Cliente.class));
    }

    @Test
    void desativar_deveSalvarClienteInativo() {
        when(clienteRepository.findById(id)).thenReturn(Optional.of(cliente));
        when(clienteRepository.save(any(Cliente.class)))
                .thenAnswer(invocacao -> invocacao.getArgument(0));

        clienteService.desativar(id);

        assertFalse(cliente.isAtivo());
        verify(clienteRepository).save(cliente);
    }
}