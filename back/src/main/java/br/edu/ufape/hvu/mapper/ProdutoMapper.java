package br.edu.ufape.hvu.mapper;

import java.util.List;
import org.springframework.stereotype.Component;
import br.edu.ufape.hvu.controller.dto.request.ProdutoRequest;
import br.edu.ufape.hvu.controller.dto.response.ProdutoResponse;
import br.edu.ufape.hvu.model.Produto;

@Component
public class ProdutoMapper {

    public Produto toEntity(ProdutoRequest request) {
        if (request == null) {
            return null;
        }

        Produto produto = new Produto();
        aplicarCampos(request, produto);
        produto.setAtivo(request.getAtivo() == null || request.getAtivo());
        return produto;
    }

    public void updateEntity(ProdutoRequest request, Produto produto) {
        if (request == null || produto == null) {
            return;
        }

        aplicarCampos(request, produto);
        if (request.getAtivo() != null) {
            produto.setAtivo(request.getAtivo());
        }
    }

    public ProdutoResponse toResponse(Produto produto) {
        if (produto == null) {
            return null;
        }

        return ProdutoResponse.builder()
                .id(produto.getId())
                .codigo(produto.getCodigo())
                .nome(produto.getNome())
                .descricao(produto.getDescricao())
                .categoria(produto.getCategoria())
                .unidadeMedida(produto.getUnidadeMedida())
                .valorUnitario(produto.getValorUnitario())
                .documentoRegistro(produto.getDocumentoRegistro())
                .ativo(produto.isAtivo())
                .build();
    }

    public List<ProdutoResponse> toResponseList(List<Produto> produtos) {
        if (produtos == null) {
            return List.of();
        }

        return produtos.stream()
                .map(this::toResponse)
                .toList();
    }

    private void aplicarCampos(ProdutoRequest request, Produto produto) {
        produto.setCodigo(normalizar(request.getCodigo()));
        produto.setNome(normalizar(request.getNome()));
        produto.setDescricao(normalizarOpcional(request.getDescricao()));
        produto.setCategoria(normalizar(request.getCategoria()));
        produto.setUnidadeMedida(normalizar(request.getUnidadeMedida()));
        if (request.getValorUnitario() != null) {
            produto.setValorUnitario(request.getValorUnitario());
        }
        produto.setDocumentoRegistro(normalizarOpcional(request.getDocumentoRegistro()));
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
