package br.edu.ufape.hvu.sfar.solicitacao.domain;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "sfar_modelo_kit")
@Getter
@Setter
@NoArgsConstructor
public class ModeloKit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nome", nullable = false, unique = true, length = 160)
    private String nome;

    @Column(name = "descricao", length = 500)
    private String descricao;

    @Column(name = "ativo", nullable = false)
    private boolean ativo = true;

    @Column(name = "criado_em", nullable = false)
    private LocalDateTime criadoEm = LocalDateTime.now();

    @OneToMany(mappedBy = "modeloKit", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<ModeloKitItem> itens = new ArrayList<>();

    public void substituirItens(List<ModeloKitItem> novosItens) {
        Map<Long, ModeloKitItem> novosPorProduto = new LinkedHashMap<>();
        for (ModeloKitItem novo : novosItens) {
            novosPorProduto.put(novo.getProduto().getId(), novo);
        }

        this.itens.removeIf(existente -> !novosPorProduto.containsKey(existente.getProduto().getId()));

        Map<Long, ModeloKitItem> existentesPorProduto = new LinkedHashMap<>();
        for (ModeloKitItem existente : this.itens) {
            existentesPorProduto.put(existente.getProduto().getId(), existente);
        }

        for (ModeloKitItem novo : novosItens) {
            Long produtoId = novo.getProduto().getId();
            ModeloKitItem existente = existentesPorProduto.get(produtoId);
            if (existente != null) {
                existente.setQuantidadePadrao(novo.getQuantidadePadrao());
                existente.setObservacao(novo.getObservacao());
            } else {
                novo.setModeloKit(this);
                this.itens.add(novo);
            }
        }
    }
}
