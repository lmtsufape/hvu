package br.edu.ufape.hvu.sfar.produto.application;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Component;
import br.edu.ufape.hvu.sfar.produto.domain.Produto;
import br.edu.ufape.hvu.sfar.produto.dto.AtualizarProdutoRequest;
import br.edu.ufape.hvu.sfar.produto.dto.CriarProdutoRequest;
import br.edu.ufape.hvu.sfar.produto.dto.ProdutoDetalheResponse;
import br.edu.ufape.hvu.sfar.produto.dto.ProdutoResumoResponse;

@Component
public class ProdutoMapper {

    public Produto toEntity(CriarProdutoRequest request) {
        if (request == null) {
            return null;
        }
        Produto produto = new Produto();
        aplicarCampos(
                produto,
                request.codigo(),
                request.nome(),
                request.descricao(),
                request.categoria(),
                request.unidadeMedida(),
                request.valorUnitario(),
                request.documentoRegistro(),
                request.controleEspecial(),
                request.exigeReceituario(),
                request.estoqueMinimo(),
                request.estoqueMaximo(),
                request.fracionavel(),
                request.conteudoPorUnidade(),
                request.unidadeConteudo()
        );
        produto.setAtivo(request.ativo() == null || request.ativo());
        return produto;
    }

    public void updateEntity(AtualizarProdutoRequest request, Produto produto) {
        if (request == null || produto == null) {
            return;
        }
        aplicarCampos(
                produto,
                request.codigo(),
                request.nome(),
                request.descricao(),
                request.categoria(),
                request.unidadeMedida(),
                request.valorUnitario(),
                request.documentoRegistro(),
                request.controleEspecial(),
                request.exigeReceituario(),
                request.estoqueMinimo(),
                request.estoqueMaximo(),
                request.fracionavel(),
                request.conteudoPorUnidade(),
                request.unidadeConteudo()
        );
        if (request.ativo() != null) {
            produto.setAtivo(request.ativo());
        }
    }

    public ProdutoResumoResponse toResumoResponse(Produto produto) {
        if (produto == null) {
            return null;
        }
        return new ProdutoResumoResponse(
                produto.getId(),
                produto.getCodigo(),
                produto.getNome(),
                produto.getCategoria(),
                produto.getUnidadeMedida(),
                produto.getValorUnitario(),
                produto.isControleEspecial(),
                produto.isExigeReceituario(),
                produto.getEstoqueMinimo(),
                produto.getEstoqueMaximo(),
                produto.isAtivo(),
                produto.isFracionavel(),
                produto.getConteudoPorUnidade(),
                produto.getUnidadeConteudo()
        );
    }

    public List<ProdutoResumoResponse> toResumoResponseList(List<Produto> produtos) {
        if (produtos == null) {
            return List.of();
        }
        return produtos.stream().map(this::toResumoResponse).toList();
    }

    public ProdutoDetalheResponse toDetalheResponse(Produto produto) {
        if (produto == null) {
            return null;
        }
        return new ProdutoDetalheResponse(
                produto.getId(),
                produto.getCodigo(),
                produto.getNome(),
                produto.getDescricao(),
                produto.getCategoria(),
                produto.getUnidadeMedida(),
                produto.getValorUnitario(),
                produto.getDocumentoRegistro(),
                produto.isControleEspecial(),
                produto.isExigeReceituario(),
                produto.getEstoqueMinimo(),
                produto.getEstoqueMaximo(),
                produto.isAtivo(),
                produto.isFracionavel(),
                produto.getConteudoPorUnidade(),
                produto.getUnidadeConteudo()
        );
    }

    private void aplicarCampos(
            Produto produto,
            String codigo,
            String nome,
            String descricao,
            String categoria,
            String unidadeMedida,
            Double valorUnitario,
            String documentoRegistro,
            Boolean controleEspecial,
            Boolean exigeReceituario,
            Integer estoqueMinimo,
            Integer estoqueMaximo,
            Boolean fracionavel,
            BigDecimal conteudoPorUnidade,
            String unidadeConteudo) {
        produto.setCodigo(normalizarObrigatorio(codigo));
        produto.setNome(normalizarObrigatorio(nome));
        produto.setDescricao(normalizarOpcional(descricao));
        produto.setCategoria(normalizarObrigatorio(categoria));
        produto.setUnidadeMedida(normalizarObrigatorio(unidadeMedida));
        if (valorUnitario != null) {
            produto.setValorUnitario(valorUnitario);
        }
        produto.setDocumentoRegistro(normalizarOpcional(documentoRegistro));
        produto.setControleEspecial(Boolean.TRUE.equals(controleEspecial));
        produto.setExigeReceituario(Boolean.TRUE.equals(exigeReceituario));
        produto.setEstoqueMinimo(estoqueMinimo != null ? estoqueMinimo : 0);
        produto.setEstoqueMaximo(estoqueMaximo);
        boolean isFrac = Boolean.TRUE.equals(fracionavel);
        produto.setFracionavel(isFrac);
        produto.setConteudoPorUnidade(isFrac ? conteudoPorUnidade : null);
        produto.setUnidadeConteudo(isFrac ? normalizarOpcional(unidadeConteudo) : null);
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
