package br.edu.ufape.hvu.sfar.solicitacao.application;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import br.edu.ufape.hvu.exception.DuplicateAccountException;
import br.edu.ufape.hvu.exception.IdNotFoundException;
import br.edu.ufape.hvu.exception.types.auth.ForbiddenOperationException;
import br.edu.ufape.hvu.sfar.produto.domain.Produto;
import br.edu.ufape.hvu.sfar.produto.domain.ProdutoRepository;
import br.edu.ufape.hvu.sfar.shared.domain.SfarDomainException;
import br.edu.ufape.hvu.sfar.solicitacao.domain.ModeloKit;
import br.edu.ufape.hvu.sfar.solicitacao.domain.ModeloKitItem;
import br.edu.ufape.hvu.sfar.solicitacao.domain.ModeloKitRepository;
import br.edu.ufape.hvu.sfar.solicitacao.dto.ModeloKitResponse;
import br.edu.ufape.hvu.sfar.solicitacao.dto.SalvarModeloKitRequest;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ModeloKitService {

    private final ModeloKitRepository modeloKitRepository;
    private final ProdutoRepository produtoRepository;

    @Transactional(readOnly = true)
    public List<ModeloKitResponse> listar(boolean apenasAtivos) {
        return modeloKitRepository.findAllWithItens(apenasAtivos).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ModeloKitResponse buscarPorId(Long id) {
        return buscarPorId(id, false);
    }

    @Transactional(readOnly = true)
    public ModeloKitResponse buscarPorId(Long id, boolean exigirAtivo) {
        ModeloKit modelo = modeloKitRepository.findByIdWithItens(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Modelo de Kit"));
        if (exigirAtivo && !modelo.isAtivo()) {
            throw new ForbiddenOperationException("Modelo de kit inativo não está disponível para consulta.");
        }
        return toResponse(modelo);
    }

    @Transactional
    public ModeloKitResponse criar(SalvarModeloKitRequest request) {
        String nome = request.nome().trim();
        if (modeloKitRepository.existsByNomeIgnoreCase(nome)) {
            throw new DuplicateAccountException("modelo de kit", "nome");
        }
        ModeloKit modelo = new ModeloKit();
        modelo.setNome(nome);
        modelo.setDescricao(normalizar(request.descricao()));
        modelo.setAtivo(request.ativo() == null || request.ativo());
        modelo.setCriadoEm(LocalDateTime.now());
        modelo.substituirItens(montarItens(request.itens()));
        ModeloKit salvo = modeloKitRepository.save(modelo);
        return toResponse(modeloKitRepository.findByIdWithItens(salvo.getId()).orElse(salvo));
    }

    @Transactional
    public ModeloKitResponse atualizar(Long id, SalvarModeloKitRequest request) {
        ModeloKit modelo = modeloKitRepository.findByIdWithItens(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Modelo de Kit"));
        String nome = request.nome().trim();
        if (modeloKitRepository.existsByNomeIgnoreCaseAndIdNot(nome, id)) {
            throw new DuplicateAccountException("modelo de kit", "nome");
        }
        modelo.setNome(nome);
        modelo.setDescricao(normalizar(request.descricao()));
        if (request.ativo() != null) {
            modelo.setAtivo(request.ativo());
        }
        modelo.substituirItens(montarItens(request.itens()));
        ModeloKit salvo = modeloKitRepository.save(modelo);
        return toResponse(modeloKitRepository.findByIdWithItens(salvo.getId()).orElse(salvo));
    }

    @Transactional
    public ModeloKitResponse alterarStatus(Long id, boolean ativo) {
        ModeloKit modelo = modeloKitRepository.findByIdWithItens(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Modelo de Kit"));
        modelo.setAtivo(ativo);
        ModeloKit salvo = modeloKitRepository.save(modelo);
        return toResponse(salvo);
    }

    @Transactional
    public void excluir(Long id) {
        ModeloKit modelo = modeloKitRepository.findById(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Modelo de Kit"));
        modeloKitRepository.delete(modelo);
    }

    private List<ModeloKitItem> montarItens(List<SalvarModeloKitRequest.ItemModeloKitRequest> itensReq) {
        Set<Long> produtoIds = new HashSet<>();
        for (var item : itensReq) {
            if (!produtoIds.add(item.produtoId())) {
                throw new SfarDomainException("Não repita o mesmo produto no modelo de kit.");
            }
        }
        Map<Long, Produto> produtos = produtoRepository.findAllById(produtoIds).stream()
                .collect(Collectors.toMap(Produto::getId, Function.identity()));
        List<ModeloKitItem> lista = new ArrayList<>();
        for (var itemReq : itensReq) {
            Produto produto = produtos.get(itemReq.produtoId());
            if (produto == null) {
                throw new IdNotFoundException(itemReq.produtoId(), "Produto");
            }
            if (!produto.isAtivo()) {
                throw new SfarDomainException("O produto " + produto.getNome() + " está inativo.");
            }
            lista.add(ModeloKitItem.criar(produto, itemReq.quantidadePadrao(), itemReq.observacao()));
        }
        return lista;
    }

    private ModeloKitResponse toResponse(ModeloKit modelo) {
        List<ModeloKitResponse.ItemModeloKitResponse> itensDto = modelo.getItens().stream()
                .map(i -> new ModeloKitResponse.ItemModeloKitResponse(
                        i.getId(),
                        i.getProduto().getId(),
                        i.getProduto().getCodigo(),
                        i.getProduto().getNome(),
                        i.getProduto().getUnidadeConsumo(),
                        i.getProduto().isControleEspecial(),
                        i.getProduto().isExigeReceituario(),
                        i.getQuantidadePadrao(),
                        i.getObservacao(),
                        i.getProduto().isFracionavel(),
                        i.getProduto().getConteudoPorUnidade(),
                        i.getProduto().getUnidadeConteudo()
                ))
                .toList();
        return new ModeloKitResponse(
                modelo.getId(),
                modelo.getNome(),
                modelo.getDescricao(),
                modelo.isAtivo(),
                modelo.getCriadoEm(),
                itensDto
        );
    }

    private static String normalizar(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
