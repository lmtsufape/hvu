package br.edu.ufape.hvu.service;

import java.util.List;
import br.edu.ufape.hvu.model.Produto;

public interface ProdutoServiceInterface {
    Produto saveProduto(Produto newInstance);

    Produto updateProduto(Produto transientObject);

    Produto findProdutoById(long id);

    List<Produto> getAllProduto();

    List<Produto> pesquisarProdutos(String termo, Boolean ativo);

    void deleteProduto(long id);

    boolean existsByCodigo(String codigo);

    boolean existsByCodigoAndIdNot(String codigo, long id);
}
