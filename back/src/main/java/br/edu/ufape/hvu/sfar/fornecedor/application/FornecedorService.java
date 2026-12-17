package br.edu.ufape.hvu.sfar.fornecedor.application;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import br.edu.ufape.hvu.exception.IdNotFoundException;
import br.edu.ufape.hvu.sfar.fornecedor.domain.Fornecedor;
import br.edu.ufape.hvu.sfar.fornecedor.domain.FornecedorRepository;
import br.edu.ufape.hvu.sfar.fornecedor.dto.AtualizarFornecedorRequest;
import br.edu.ufape.hvu.sfar.fornecedor.dto.CriarFornecedorRequest;
import br.edu.ufape.hvu.sfar.fornecedor.dto.FornecedorDetalheResponse;
import br.edu.ufape.hvu.sfar.fornecedor.dto.FornecedorOptionResponse;
import br.edu.ufape.hvu.sfar.fornecedor.dto.FornecedorResumoResponse;
import br.edu.ufape.hvu.sfar.shared.domain.SfarDomainException;
import br.edu.ufape.hvu.sfar.shared.validation.CnpjValidator;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class FornecedorService {

    private final FornecedorRepository fornecedorRepository;
    private final FornecedorMapper fornecedorMapper;

    @Transactional(readOnly = true)
    public List<FornecedorResumoResponse> pesquisar(String termo, Boolean ativo) {
        String termoNormalizado = termo == null ? "" : termo.trim();
        boolean temTermo = !termoNormalizado.isEmpty();
        String padrao = temTermo ? "%" + termoNormalizado.toLowerCase() + "%" : "";

        String digitos = CnpjValidator.normalizarCnpj(termoNormalizado);
        boolean temDigitos = digitos != null && !digitos.isEmpty();
        String padraoDigitos = temDigitos ? "%" + digitos + "%" : "";

        List<Fornecedor> fornecedores = fornecedorRepository.pesquisar(
                temTermo,
                padrao,
                temDigitos,
                padraoDigitos,
                ativo != null,
                Boolean.TRUE.equals(ativo)
        );
        return fornecedorMapper.toResumoResponseList(fornecedores);
    }

    @Transactional(readOnly = true)
    public List<FornecedorOptionResponse> listarOpcoesAtivas() {
        return fornecedorRepository.listarOpcoesAtivas();
    }

    @Transactional(readOnly = true)
    public FornecedorDetalheResponse buscarPorId(long id) {
        Fornecedor fornecedor = fornecedorRepository.findById(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Fornecedor"));
        return fornecedorMapper.toDetalheResponse(fornecedor);
    }

    @Transactional
    public FornecedorDetalheResponse criar(CriarFornecedorRequest request) {
        if (request == null) {
            throw new SfarDomainException("001", "Dados do fornecedor são obrigatórios.");
        }
        String cnpjNormalizado = CnpjValidator.normalizarCnpj(request.cnpj());
        if (!CnpjValidator.isCnpjValido(cnpjNormalizado)) {
            throw new SfarDomainException("001", "CNPJ do fornecedor inválido.");
        }
        if (fornecedorRepository.existsByCnpj(cnpjNormalizado)) {
            throw new SfarDomainException("002", "Já existe um fornecedor cadastrado com o CNPJ informado.");
        }

        Fornecedor novo = fornecedorMapper.toEntity(request);
        Fornecedor salvo = fornecedorRepository.save(novo);
        return fornecedorMapper.toDetalheResponse(salvo);
    }

    @Transactional
    public FornecedorDetalheResponse atualizar(long id, AtualizarFornecedorRequest request) {
        if (request == null) {
            throw new SfarDomainException("001", "Dados do fornecedor são obrigatórios.");
        }
        Fornecedor existente = fornecedorRepository.findById(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Fornecedor"));

        String cnpjNormalizado = CnpjValidator.normalizarCnpj(request.cnpj());
        if (!CnpjValidator.isCnpjValido(cnpjNormalizado)) {
            throw new SfarDomainException("001", "CNPJ do fornecedor inválido.");
        }
        if (fornecedorRepository.existsByCnpjAndIdNot(cnpjNormalizado, id)) {
            throw new SfarDomainException("002", "Já existe um fornecedor cadastrado com o CNPJ informado.");
        }

        fornecedorMapper.updateEntity(request, existente);
        Fornecedor atualizado = fornecedorRepository.save(existente);
        return fornecedorMapper.toDetalheResponse(atualizado);
    }

    @Transactional
    public FornecedorDetalheResponse alterarStatus(long id, boolean ativo) {
        Fornecedor existente = fornecedorRepository.findById(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Fornecedor"));
        existente.alterarStatus(ativo);
        Fornecedor atualizado = fornecedorRepository.save(existente);
        return fornecedorMapper.toDetalheResponse(atualizado);
    }

    @Transactional
    public void excluir(long id) {
        Fornecedor existente = fornecedorRepository.findById(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Fornecedor"));
        if (fornecedorRepository.possuiVinculos(id)) {
            throw new SfarDomainException(
                    "Não é possível excluir um fornecedor que já possui notas de entrada vinculadas. Inative-o no cadastro.");
        }
        fornecedorRepository.delete(existente);
    }
}
