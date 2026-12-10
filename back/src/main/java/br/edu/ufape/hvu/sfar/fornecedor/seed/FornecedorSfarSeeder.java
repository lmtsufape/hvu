package br.edu.ufape.hvu.sfar.fornecedor.seed;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import br.edu.ufape.hvu.sfar.fornecedor.domain.Fornecedor;
import br.edu.ufape.hvu.sfar.fornecedor.domain.FornecedorRepository;
import br.edu.ufape.hvu.sfar.shared.seed.SfarSeeder;
import lombok.RequiredArgsConstructor;

@Component
@Order(20)
@Profile({ "dev", "docker" })
@ConditionalOnProperty(name = "sfar.seed.enabled", havingValue = "true", matchIfMissing = false)
@RequiredArgsConstructor
public class FornecedorSfarSeeder implements SfarSeeder {

    private static final Logger log = LoggerFactory.getLogger(FornecedorSfarSeeder.class);

    private final FornecedorRepository fornecedorRepository;

    @Override
    public String nome() {
        return "fornecedor";
    }

    @Override
    @Transactional
    public void seed() {
        List<FornecedorSeedData> fornecedores = List.of(
                new FornecedorSeedData(
                        "Distribuidora FarmaVet Nordeste Ltda",
                        "FarmaVet Nordeste",
                        "11222333000181",
                        "(87) 3761-2100",
                        "vendas@farmavetnordeste.com.br",
                        true
                ),
                new FornecedorSeedData(
                        "BioHospitalar Insumos Veterinários S.A.",
                        "BioHospitalar Vet",
                        "04252011000110",
                        "(81) 3421-8890",
                        "comercial@biohospitalarvet.com.br",
                        true
                ),
                new FornecedorSeedData(
                        "MedCirúrgica Agreste Equipamentos e Materiais Ltda",
                        "MedCirúrgica Agreste",
                        "27865757000102",
                        "(87) 99612-4410",
                        "contato@medcirurgicaagreste.com.br",
                        true
                )
        );

        int criados = 0;
        for (FornecedorSeedData item : fornecedores) {
            if (fornecedorRepository.existsByCnpj(item.cnpj())) {
                continue;
            }
            Fornecedor fornecedor = new Fornecedor();
            fornecedor.setNome(item.nome());
            fornecedor.setNomeFantasia(item.nomeFantasia());
            fornecedor.setCnpj(item.cnpj());
            fornecedor.setContato(item.contato());
            fornecedor.setEmail(item.email());
            fornecedor.setAtivo(item.ativo());
            fornecedorRepository.save(fornecedor);
            criados++;
        }

        if (criados > 0) {
            log.info("Seeder SFAR: {} fornecedor(es) criados.", criados);
        }
    }

    private record FornecedorSeedData(
            String nome,
            String nomeFantasia,
            String cnpj,
            String contato,
            String email,
            boolean ativo
    ) {
    }
}
