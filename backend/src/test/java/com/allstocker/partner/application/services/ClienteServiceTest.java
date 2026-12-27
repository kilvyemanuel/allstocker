package com.allstocker.partner.application.services;

import com.allstocker.partner.application.dtos.ClienteRequest;
import com.allstocker.partner.application.dtos.ClienteResponse;
import com.allstocker.partner.domain.entities.Cliente;
import com.allstocker.partner.infrastructure.repositories.ClienteRepository;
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
        Page<Cliente> pagina = new PageImpl<>(List.of(cliente));

        when(clienteRepository.findAll(pageable)).thenReturn(pagina);

        Page<ClienteResponse> resultado = clienteService.listar(pageable);

        assertEquals(1, resultado.getTotalElements());
        assertEquals("Ana Silva", resultado.getContent().get(0).nome());
        verify(clienteRepository).findAll(pageable);
    }

    @Test
    void buscar_quandoClienteExiste_deveRetornarResponse() {
        when(clienteRepository.findById(id)).thenReturn(Optional.of(cliente));

        ClienteResponse resultado = clienteService.buscar(id);

        assertEquals(id, resultado.id());
        assertEquals("Ana Silva", resultado.nome());
    }

    @Test
    void buscar_quandoClienteNaoExiste_deveRetornar404() {
        when(clienteRepository.findById(id)).thenReturn(Optional.empty());

        ResponseStatusException erro = assertThrows(
                ResponseStatusException.class,
                () -> clienteService.buscar(id)
        );

        assertEquals(HttpStatus.NOT_FOUND, erro.getStatusCode());
    }

    @Test
    void criar_quandoDocumentoEstaLivre_deveSalvarCliente() {
        ClienteRequest request = new ClienteRequest(
                "Ana Silva",
                "12345678901",
                "999999999",
                "ana@email.com",
                true
        );

        when(clienteRepository.existsByDocumento(request.documento()))
                .thenReturn(false);
        when(clienteRepository.save(any(Cliente.class)))
                .thenAnswer(invocacao -> {
                    Cliente salvo = invocacao.getArgument(0);
                    salvo.setId(id);
                    return salvo;
                });

        ClienteResponse resultado = clienteService.criar(request);

        assertEquals(id, resultado.id());
        assertEquals("Ana Silva", resultado.nome());

        ArgumentCaptor<Cliente> captor = ArgumentCaptor.forClass(Cliente.class);
        verify(clienteRepository).save(captor.capture());
        assertEquals("12345678901", captor.getValue().getDocumento());
    }

    @Test
    void criar_quandoDocumentoJaExiste_deveRetornar409() {
        ClienteRequest request = new ClienteRequest(
                "Ana Silva",
                "12345678901",
                "999999999",
                "ana@email.com",
                true
        );

        when(clienteRepository.existsByDocumento(request.documento()))
                .thenReturn(true);

        ResponseStatusException erro = assertThrows(
                ResponseStatusException.class,
                () -> clienteService.criar(request)
        );

        assertEquals(HttpStatus.CONFLICT, erro.getStatusCode());
        verify(clienteRepository, never()).save(any(Cliente.class));
    }

    @Test
    void atualizar_quandoDocumentoPertenceOutroCliente_deveRetornar409() {
        ClienteRequest request = new ClienteRequest(
                "Ana Silva",
                "11111111111",
                "999999999",
                "ana@email.com",
                true
        );

        when(clienteRepository.findById(id)).thenReturn(Optional.of(cliente));
        when(clienteRepository.existsByDocumentoAndIdNot(
                request.documento(),
                id
        )).thenReturn(true);

        ResponseStatusException erro = assertThrows(
                ResponseStatusException.class,
                () -> clienteService.atualizar(id, request)
        );

        assertEquals(HttpStatus.CONFLICT, erro.getStatusCode());
        verify(clienteRepository, never()).save(any(Cliente.class));
    }

    @Test
    void atualizar_quandoDadosValidos_deveAtualizarClienteExistente() {
        ClienteRequest request = new ClienteRequest(
                "Ana Souza",
                "12345678901",
                "988888888",
                "ana.souza@email.com",
                true
        );

        when(clienteRepository.findById(id)).thenReturn(Optional.of(cliente));
        when(clienteRepository.existsByDocumentoAndIdNot(
                request.documento(),
                id
        )).thenReturn(false);
        when(clienteRepository.save(any(Cliente.class)))
                .thenAnswer(invocacao -> invocacao.getArgument(0));

        ClienteResponse resultado = clienteService.atualizar(id, request);

        assertEquals(id, resultado.id());
        assertEquals("Ana Souza", resultado.nome());
        assertEquals("ana.souza@email.com", resultado.email());
    }

    @Test
    void desativar_deveSalvarClienteComoInativo() {
        when(clienteRepository.findById(id)).thenReturn(Optional.of(cliente));
        when(clienteRepository.save(any(Cliente.class)))
                .thenAnswer(invocacao -> invocacao.getArgument(0));

        clienteService.desativar(id);

        assertFalse(cliente.isAtivo());
        verify(clienteRepository).save(cliente);
    }
}