package br.edu.ufape.hvu.sfar.fornecedor.application;

import java.util.List;
import org.springframework.stereotype.Component;
import br.edu.ufape.hvu.sfar.fornecedor.domain.Fornecedor;
import br.edu.ufape.hvu.sfar.fornecedor.dto.AtualizarFornecedorRequest;
import br.edu.ufape.hvu.sfar.fornecedor.dto.CriarFornecedorRequest;
import br.edu.ufape.hvu.sfar.fornecedor.dto.FornecedorDetalheResponse;
import br.edu.ufape.hvu.sfar.fornecedor.dto.FornecedorResumoResponse;
import br.edu.ufape.hvu.sfar.shared.validation.CnpjValidator;

@Component
public class FornecedorMapper {

    public Fornecedor toEntity(CriarFornecedorRequest request) {
        if (request == null) {
            return null;
        }
        Fornecedor fornecedor = new Fornecedor();
        aplicarCampos(
                fornecedor,
                request.nome(),
                request.nomeFantasia(),
                request.cnpj(),
                request.contato(),
                request.email()
        );
        fornecedor.setAtivo(request.ativo() == null || request.ativo());
        return fornecedor;
    }

    public void updateEntity(AtualizarFornecedorRequest request, Fornecedor fornecedor) {
        if (request == null || fornecedor == null) {
            return;
        }
        aplicarCampos(
                fornecedor,
                request.nome(),
                request.nomeFantasia(),
                request.cnpj(),
                request.contato(),
                request.email()
        );
        if (request.ativo() != null) {
            fornecedor.setAtivo(request.ativo());
        }
    }

    public FornecedorResumoResponse toResumoResponse(Fornecedor fornecedor) {
        if (fornecedor == null) {
            return null;
        }
        return new FornecedorResumoResponse(
                fornecedor.getId(),
                fornecedor.getNome(),
                fornecedor.getNomeFantasia(),
                fornecedor.getCnpj(),
                fornecedor.getContato(),
                fornecedor.getEmail(),
                fornecedor.isAtivo()
        );
    }

    public List<FornecedorResumoResponse> toResumoResponseList(List<Fornecedor> fornecedores) {
        if (fornecedores == null) {
            return List.of();
        }
        return fornecedores.stream().map(this::toResumoResponse).toList();
    }

    public FornecedorDetalheResponse toDetalheResponse(Fornecedor fornecedor) {
        if (fornecedor == null) {
            return null;
        }
        return new FornecedorDetalheResponse(
                fornecedor.getId(),
                fornecedor.getNome(),
                fornecedor.getNomeFantasia(),
                fornecedor.getCnpj(),
                fornecedor.getContato(),
                fornecedor.getEmail(),
                fornecedor.isAtivo()
        );
    }

    private void aplicarCampos(
            Fornecedor fornecedor,
            String nome,
            String nomeFantasia,
            String cnpj,
            String contato,
            String email) {
        fornecedor.setNome(normalizarObrigatorio(nome));
        fornecedor.setNomeFantasia(normalizarOpcional(nomeFantasia));
        fornecedor.setCnpj(CnpjValidator.normalizarCnpj(cnpj));
        fornecedor.setContato(normalizarOpcional(contato));
        fornecedor.setEmail(normalizarOpcional(email));
    }

    private String normalizarObrigatorio(String valor) {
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
