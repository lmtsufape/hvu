package br.edu.ufape.hvu.mapper;

import java.util.List;
import org.springframework.stereotype.Component;
import br.edu.ufape.hvu.controller.dto.request.FornecedorRequest;
import br.edu.ufape.hvu.controller.dto.response.FornecedorResponse;
import br.edu.ufape.hvu.model.Fornecedor;
import br.edu.ufape.hvu.validation.CnpjValidator;

@Component
public class FornecedorMapper {

    public Fornecedor toEntity(FornecedorRequest request) {
        if (request == null) {
            return null;
        }

        Fornecedor fornecedor = new Fornecedor();
        aplicarCampos(request, fornecedor);
        fornecedor.setAtivo(request.getAtivo() == null || request.getAtivo());
        return fornecedor;
    }

    public void updateEntity(FornecedorRequest request, Fornecedor fornecedor) {
        if (request == null || fornecedor == null) {
            return;
        }

        aplicarCampos(request, fornecedor);
        if (request.getAtivo() != null) {
            fornecedor.setAtivo(request.getAtivo());
        }
    }

    public FornecedorResponse toResponse(Fornecedor fornecedor) {
        if (fornecedor == null) {
            return null;
        }

        return FornecedorResponse.builder()
                .id(fornecedor.getId())
                .nome(fornecedor.getNome())
                .cnpj(fornecedor.getCnpj())
                .contato(fornecedor.getContato())
                .email(fornecedor.getEmail())
                .ativo(fornecedor.isAtivo())
                .build();
    }

    public List<FornecedorResponse> toResponseList(List<Fornecedor> fornecedores) {
        if (fornecedores == null) {
            return List.of();
        }

        return fornecedores.stream()
                .map(this::toResponse)
                .toList();
    }

    private void aplicarCampos(FornecedorRequest request, Fornecedor fornecedor) {
        fornecedor.setNome(normalizar(request.getNome()));
        fornecedor.setCnpj(CnpjValidator.normalizarCnpj(request.getCnpj()));
        fornecedor.setContato(normalizarOpcional(request.getContato()));
        fornecedor.setEmail(normalizarOpcional(request.getEmail()));
    }

    private String normalizar(String valor) {
        return valor == null ? null : valor.trim();
    }

    private String normalizarOpcional(String valor) {
        if (valor == null) {
            return null;
        }
        String trimmed = valor.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
