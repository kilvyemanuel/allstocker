package com.allstocker.partner.application.services;

import com.allstocker.partner.application.dtos.ClienteRequest;
import com.allstocker.partner.application.dtos.ClienteResponse;
import com.allstocker.partner.domain.entities.Cliente;
import com.allstocker.partner.infrastructure.repositories.ClienteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ClienteService {

    private final ClienteRepository clienteRepository;

    @Transactional(readOnly = true)
    public Page<ClienteResponse> listar(Pageable pageable) {
        return clienteRepository.findAll(pageable)
                .map(ClienteResponse::from);
    }

    @Transactional(readOnly = true)
    public ClienteResponse buscar(UUID id) {
        Cliente cliente = buscarEntidade(id);
        return ClienteResponse.from(cliente);
    }

    @Transactional
    public ClienteResponse criar(ClienteRequest request) {
        if (clienteRepository.existsByDocumento(request.documento())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Já existe um cliente com esse documento"
            );
        }

        Cliente cliente = new Cliente();
        cliente.setNome(request.nome());
        cliente.setDocumento(request.documento());
        cliente.setTelefone(request.telefone());
        cliente.setEmail(request.email());
        cliente.setAtivo(request.ativo() == null || request.ativo());

        Cliente clienteSalvo = clienteRepository.save(cliente);

        return ClienteResponse.from(clienteSalvo);
    }

    @Transactional
    public ClienteResponse atualizar(UUID id, ClienteRequest request) {
        Cliente cliente = buscarEntidade(id);

        boolean documentoPertenceOutroCliente =
                clienteRepository.existsByDocumentoAndIdNot(
                        request.documento(),
                        id
                );

        if (documentoPertenceOutroCliente) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Esse documento já pertence a outro cliente"
            );
        }

        cliente.setNome(request.nome());
        cliente.setDocumento(request.documento());
        cliente.setTelefone(request.telefone());
        cliente.setEmail(request.email());
        if (request.ativo() != null) {
            cliente.setAtivo(request.ativo());
        }
        Cliente clienteAtualizado = clienteRepository.save(cliente);

        return ClienteResponse.from(clienteAtualizado);
    }

    @Transactional
    public void desativar(UUID id) {
        Cliente cliente = buscarEntidade(id);
        cliente.setAtivo(false);
        clienteRepository.save(cliente);
    }

    private Cliente buscarEntidade(UUID id) {
        return clienteRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Cliente não encontrado"
                ));
    }
}