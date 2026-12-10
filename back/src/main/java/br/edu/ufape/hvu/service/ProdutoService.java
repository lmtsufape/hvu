package br.edu.ufape.hvu.service;

import java.util.List;
import org.springframework.stereotype.Service;
import br.edu.ufape.hvu.exception.IdNotFoundException;
import br.edu.ufape.hvu.model.Produto;
import br.edu.ufape.hvu.repository.ProdutoRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProdutoService implements ProdutoServiceInterface {
    private final ProdutoRepository repository;

    @Override
    public Produto saveProduto(Produto newInstance) {
        return repository.save(newInstance);
    }

    @Override
    public Produto updateProduto(Produto transientObject) {
        return repository.save(transientObject);
    }

    @Override
    public Produto findProdutoById(long id) {
        return repository.findById(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Produto"));
    }

    @Override
    public List<Produto> getAllProduto() {
        return repository.findAllByOrderByNomeAscIdAsc();
    }

    @Override
    public List<Produto> pesquisarProdutos(String termo, Boolean ativo) {
        String termoNormalizado = termo == null ? "" : termo.trim();
        boolean temTermo = !termoNormalizado.isEmpty();

        if (!temTermo && ativo == null) {
            return repository.findAllByOrderByNomeAscIdAsc();
        }
        if (!temTermo) {
            return repository.findByAtivoOrderByNomeAscIdAsc(ativo);
        }

        String padrao = "%" + termoNormalizado.toLowerCase() + "%";
        if (ativo == null) {
            return repository.pesquisarPorTermo(padrao);
        }
        return repository.pesquisarPorTermoEAtivo(padrao, ativo);
    }

    @Override
    public void deleteProduto(long id) {
        Produto obj = repository.findById(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Produto"));
        repository.delete(obj);
    }

    @Override
    public boolean existsByCodigo(String codigo) {
        return repository.existsByCodigo(codigo);
    }

    @Override
    public boolean existsByCodigoAndIdNot(String codigo, long id) {
        return repository.existsByCodigoAndIdNot(codigo, id);
    }
}
