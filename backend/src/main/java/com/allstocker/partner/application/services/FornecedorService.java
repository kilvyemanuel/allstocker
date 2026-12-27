package com.allstocker.partner.application.services;

import com.allstocker.partner.application.dtos.FornecedorRequest;
import com.allstocker.partner.application.dtos.FornecedorResponse;
import com.allstocker.partner.domain.entities.Fornecedor;
import com.allstocker.partner.infrastructure.repositories.FornecedorRepository;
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
public class FornecedorService {

    private final FornecedorRepository fornecedorRepository;


    private Fornecedor buscarEntidade(UUID id) {
        return fornecedorRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Cliente não encontrado"
                ));
    }

    @Transactional(readOnly = true)
    public Page<FornecedorResponse> listar(Pageable pageable){
        return fornecedorRepository.findAll(pageable)
                .map(FornecedorResponse::from);

    }

    @Transactional(readOnly = true)
    public FornecedorResponse buscar(UUID id){
        Fornecedor fornecedor = buscarEntidade(id);
        return FornecedorResponse.from(fornecedor);
    }

    @Transactional
    public FornecedorResponse criar(FornecedorRequest request){
        if (fornecedorRepository.existsByDocumento(request.documento())){
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Já existe um fornecedor com esse documento"
            );
        }
        Fornecedor fornecedor = new Fornecedor();
        fornecedor.setNome(request.nome());
        fornecedor.setDocumento(request.documento());
        fornecedor.setEmail(request.email());
        fornecedor.setTelefone(request.telefone());
        fornecedor.setAtivo(request.ativo() == null || request.ativo());

        Fornecedor fornecedorSalvo = fornecedorRepository.save(fornecedor);
        return FornecedorResponse.from(fornecedorSalvo);
    }

    @Transactional
    public FornecedorResponse atualizar(UUID id, FornecedorRequest request){
        Fornecedor fornecedor = buscarEntidade(id);

        boolean documentoPertenceOutroFornecedor =
                fornecedorRepository.existsByDocumentoAndIdNot(
                        request.documento(),
                        id
                );
        if (documentoPertenceOutroFornecedor) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Esse documento já pertence a outro fornecedor"
            );
        }

        fornecedor.setNome(request.nome());
        fornecedor.setDocumento(request.documento());
        fornecedor.setEmail(request.email());
        fornecedor.setTelefone(request.telefone());
        if (request.ativo() != null) {
            fornecedor.setAtivo(request.ativo());
        }

        Fornecedor fornecedorAtualizado = fornecedorRepository.save(fornecedor);
        return FornecedorResponse.from(fornecedorAtualizado);
    }

    @Transactional
    public void desativar(UUID id) {
        Fornecedor fornecedor = buscarEntidade(id);
        fornecedor.setAtivo(false);
        fornecedorRepository.save(fornecedor);
    }

}
