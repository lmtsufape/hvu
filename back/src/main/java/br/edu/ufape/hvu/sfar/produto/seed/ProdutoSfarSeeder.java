package br.edu.ufape.hvu.sfar.produto.seed;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import br.edu.ufape.hvu.sfar.produto.domain.Produto;
import br.edu.ufape.hvu.sfar.produto.domain.ProdutoRepository;
import br.edu.ufape.hvu.sfar.shared.seed.SfarSeeder;
import lombok.RequiredArgsConstructor;

@Component
@Order(30)
@Profile({ "dev", "docker" })
@ConditionalOnProperty(name = "sfar.seed.enabled", havingValue = "true", matchIfMissing = false)
@RequiredArgsConstructor
public class ProdutoSfarSeeder implements SfarSeeder {

    private static final Logger log = LoggerFactory.getLogger(ProdutoSfarSeeder.class);

    private final ProdutoRepository produtoRepository;

    @Override
    public String nome() {
        return "produto";
    }

    @Override
    @Transactional
    public void seed() {
        List<ProdutoSeedData> produtos = List.of(
                new ProdutoSeedData(
                        "MED-001",
                        "Amoxicilina + Clavulanato de Potássio 250mg",
                        "Antibiótico beta-lactâmico de amplo espectro para uso oral em pequenos animais.",
                        "Medicamento",
                        "CX",
                        48.50,
                        "MAPA-10421",
                        false,
                        false,
                        15,
                        120,
                        true
                ),
                new ProdutoSeedData(
                        "MED-002",
                        "Cloridrato de Tramadol 50mg/mL (Ampola 2mL)",
                        "Analgésico opioide sujeito a controle especial e receituário.",
                        "Medicamento",
                        "AMP",
                        9.80,
                        "ANVISA-344-2091",
                        true,
                        true,
                        20,
                        150,
                        true
                ),
                new ProdutoSeedData(
                        "MED-003",
                        "Propofol 10mg/mL Emulsão Injetável (Frasco 20mL)",
                        "Agente anestésico intravenoso de ação rápida para indução e manutenção.",
                        "Medicamento",
                        "FR",
                        34.90,
                        "ANVISA-344-5510",
                        true,
                        true,
                        10,
                        80,
                        true
                ),
                new ProdutoSeedData(
                        "MAT-001",
                        "Seringa Descartável 5mL com Agulha 25x7mm",
                        "Seringa estéril de uso único com bico Luer Slip e agulha hipodérmica.",
                        "Material Hospitalar",
                        "UN",
                        0.85,
                        "ANVISA-80117580",
                        false,
                        false,
                        100,
                        1000,
                        true
                ),
                new ProdutoSeedData(
                        "INS-001",
                        "Fio de Sutura Nylon 3-0 Agulhado (Envelope)",
                        "Fio monofilamentar não absorvível estéril para sutura cirúrgica.",
                        "Insumo Cirúrgico",
                        "UN",
                        6.40,
                        "ANVISA-80229012",
                        false,
                        false,
                        30,
                        250,
                        true
                ),
                new ProdutoSeedData(
                        "MED-004",
                        "Dipirona Sódica Veterinária 500mg/mL (Descontinuado)",
                        "Apresentação antiga mantida inativa para rastreabilidade de histórico.",
                        "Medicamento",
                        "FR",
                        14.20,
                        "MAPA-00881",
                        false,
                        false,
                        5,
                        50,
                        false
                )
        );

        int criados = 0;
        for (ProdutoSeedData item : produtos) {
            if (produtoRepository.existsByCodigo(item.codigo())) {
                continue;
            }
            Produto produto = new Produto();
            produto.setCodigo(item.codigo());
            produto.setNome(item.nome());
            produto.setDescricao(item.descricao());
            produto.setCategoria(item.categoria());
            produto.setUnidadeMedida(item.unidadeMedida());
            produto.setValorUnitario(item.valorUnitario());
            produto.setDocumentoRegistro(item.documentoRegistro());
            produto.setControleEspecial(item.controleEspecial());
            produto.setExigeReceituario(item.exigeReceituario());
            produto.setEstoqueMinimo(item.estoqueMinimo());
            produto.setEstoqueMaximo(item.estoqueMaximo());
            produto.setAtivo(item.ativo());
            produtoRepository.save(produto);
            criados++;
        }

        if (criados > 0) {
            log.info("Seeder SFAR: {} produto(s) criados.", criados);
        }
    }

    private record ProdutoSeedData(
            String codigo,
            String nome,
            String descricao,
            String categoria,
            String unidadeMedida,
            double valorUnitario,
            String documentoRegistro,
            boolean controleEspecial,
            boolean exigeReceituario,
            int estoqueMinimo,
            Integer estoqueMaximo,
            boolean ativo
    ) {
    }
}
