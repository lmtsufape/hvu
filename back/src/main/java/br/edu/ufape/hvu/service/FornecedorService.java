package br.edu.ufape.hvu.service;

import java.util.List;
import org.springframework.stereotype.Service;
import br.edu.ufape.hvu.exception.IdNotFoundException;
import br.edu.ufape.hvu.model.Fornecedor;
import br.edu.ufape.hvu.repository.FornecedorRepository;
import br.edu.ufape.hvu.validation.CnpjValidator;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class FornecedorService implements FornecedorServiceInterface {
    private final FornecedorRepository repository;

    @Override
    public Fornecedor saveFornecedor(Fornecedor newInstance) {
        return repository.save(newInstance);
    }

    @Override
    public Fornecedor updateFornecedor(Fornecedor transientObject) {
        return repository.save(transientObject);
    }

    @Override
    public Fornecedor findFornecedorById(long id) {
        return repository.findById(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Fornecedor"));
    }

    @Override
    public List<Fornecedor> getAllFornecedor() {
        return repository.findAllByOrderByNomeAscIdAsc();
    }

    @Override
    public List<Fornecedor> pesquisarFornecedores(String termo, Boolean ativo) {
        String termoNormalizado = termo == null ? "" : termo.trim();
        boolean temTermo = !termoNormalizado.isEmpty();

        if (!temTermo && ativo == null) {
            return repository.findAllByOrderByNomeAscIdAsc();
        }
        if (!temTermo) {
            return repository.findByAtivoOrderByNomeAscIdAsc(ativo);
        }

        String padrao = "%" + termoNormalizado.toLowerCase() + "%";
        String digitos = CnpjValidator.normalizarCnpj(termoNormalizado);
        boolean temDigitos = digitos != null && !digitos.isEmpty();
        String padraoDigitos = temDigitos ? "%" + digitos + "%" : "";

        if (ativo == null) {
            return repository.pesquisarPorTermo(padrao, temDigitos, padraoDigitos);
        }
        return repository.pesquisarPorTermoEAtivo(padrao, temDigitos, padraoDigitos, ativo);
    }

    @Override
    public void deleteFornecedor(long id) {
        Fornecedor obj = repository.findById(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Fornecedor"));
        repository.delete(obj);
    }

    @Override
    public boolean existsByCnpj(String cnpj) {
        return repository.existsByCnpj(cnpj);
    }

    @Override
    public boolean existsByCnpjAndIdNot(String cnpj, long id) {
        return repository.existsByCnpjAndIdNot(cnpj, id);
    }
}
