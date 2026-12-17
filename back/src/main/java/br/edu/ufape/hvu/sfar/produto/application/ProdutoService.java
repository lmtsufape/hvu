package br.edu.ufape.hvu.sfar.produto.application;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import br.edu.ufape.hvu.exception.IdNotFoundException;
import br.edu.ufape.hvu.sfar.produto.domain.Produto;
import br.edu.ufape.hvu.sfar.produto.domain.ProdutoRepository;
import br.edu.ufape.hvu.sfar.produto.dto.AtualizarProdutoRequest;
import br.edu.ufape.hvu.sfar.produto.dto.CriarProdutoRequest;
import br.edu.ufape.hvu.sfar.produto.dto.ProdutoDetalheResponse;
import br.edu.ufape.hvu.sfar.produto.dto.ProdutoOptionResponse;
import br.edu.ufape.hvu.sfar.produto.dto.ProdutoResumoResponse;
import br.edu.ufape.hvu.sfar.shared.domain.SfarDomainException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProdutoService {

    private final ProdutoRepository produtoRepository;
    private final ProdutoMapper produtoMapper;

    @Transactional(readOnly = true)
    public List<ProdutoResumoResponse> pesquisar(
            String termo,
            Boolean ativo,
            String categoria,
            Boolean controleEspecial) {
        String termoNormalizado = termo == null ? "" : termo.trim();
        boolean temTermo = !termoNormalizado.isEmpty();
        String padrao = temTermo ? "%" + termoNormalizado.toLowerCase() + "%" : "";

        String categoriaNormalizada = categoria == null ? "" : categoria.trim();
        boolean filtrarCategoria = !categoriaNormalizada.isEmpty();

        List<Produto> produtos = produtoRepository.pesquisar(
                temTermo,
                padrao,
                ativo != null,
                Boolean.TRUE.equals(ativo),
                filtrarCategoria,
                categoriaNormalizada.toLowerCase(),
                controleEspecial != null,
                Boolean.TRUE.equals(controleEspecial)
        );
        return produtoMapper.toResumoResponseList(produtos);
    }

    @Transactional(readOnly = true)
    public List<ProdutoOptionResponse> listarOpcoesAtivas(Boolean controleEspecial) {
        return produtoRepository.listarOpcoesAtivas(
                controleEspecial != null,
                Boolean.TRUE.equals(controleEspecial)
        );
    }

    @Transactional(readOnly = true)
    public ProdutoDetalheResponse buscarPorId(long id) {
        Produto produto = produtoRepository.findById(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Produto"));
        return produtoMapper.toDetalheResponse(produto);
    }

    @Transactional
    public ProdutoDetalheResponse criar(CriarProdutoRequest request) {
        if (request == null) {
            throw new SfarDomainException("001", "Dados do produto são obrigatórios.");
        }
        String codigoNormalizado = request.codigo().trim();
        if (produtoRepository.existsByCodigo(codigoNormalizado)) {
            throw new SfarDomainException("002", "Já existe um produto cadastrado com o código informado.");
        }

        Produto novo = produtoMapper.toEntity(request);
        novo.validarRegrasDominio();

        Produto salvo = produtoRepository.save(novo);
        return produtoMapper.toDetalheResponse(salvo);
    }

    @Transactional
    public ProdutoDetalheResponse atualizar(long id, AtualizarProdutoRequest request) {
        if (request == null) {
            throw new SfarDomainException("001", "Dados do produto são obrigatórios.");
        }
        Produto existente = produtoRepository.findById(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Produto"));

        String codigoNormalizado = request.codigo().trim();
        if (produtoRepository.existsByCodigoAndIdNot(codigoNormalizado, id)) {
            throw new SfarDomainException("002", "Já existe um produto cadastrado com o código informado.");
        }

        produtoMapper.updateEntity(request, existente);
        existente.validarRegrasDominio();

        Produto atualizado = produtoRepository.save(existente);
        return produtoMapper.toDetalheResponse(atualizado);
    }

    @Transactional
    public ProdutoDetalheResponse alterarStatus(long id, boolean ativo) {
        Produto existente = produtoRepository.findById(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Produto"));
        existente.alterarStatus(ativo);
        Produto atualizado = produtoRepository.save(existente);
        return produtoMapper.toDetalheResponse(atualizado);
    }

    @Transactional
    public void excluir(long id) {
        Produto existente = produtoRepository.findById(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Produto"));
        if (produtoRepository.possuiVinculos(id)) {
            throw new SfarDomainException(
                    "Não é possível excluir um produto que já possui lotes, movimentações, solicitações ou modelos de kit vinculados. Inative-o no catálogo.");
        }
        produtoRepository.delete(existente);
    }
}
