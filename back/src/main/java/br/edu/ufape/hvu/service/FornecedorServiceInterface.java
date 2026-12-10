package br.edu.ufape.hvu.service;

import java.util.List;
import br.edu.ufape.hvu.model.Fornecedor;

public interface FornecedorServiceInterface {
    Fornecedor saveFornecedor(Fornecedor newInstance);

    Fornecedor updateFornecedor(Fornecedor transientObject);

    Fornecedor findFornecedorById(long id);

    List<Fornecedor> getAllFornecedor();

    List<Fornecedor> pesquisarFornecedores(String termo, Boolean ativo);

    void deleteFornecedor(long id);

    boolean existsByCnpj(String cnpj);

    boolean existsByCnpjAndIdNot(String cnpj, long id);
}
