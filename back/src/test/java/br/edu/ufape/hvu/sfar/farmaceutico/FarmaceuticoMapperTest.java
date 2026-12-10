package br.edu.ufape.hvu.sfar.farmaceutico;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import br.edu.ufape.hvu.sfar.farmaceutico.application.FarmaceuticoMapper;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.Farmaceutico;
import br.edu.ufape.hvu.sfar.farmaceutico.dto.AtualizarFarmaceuticoRequest;
import br.edu.ufape.hvu.sfar.farmaceutico.dto.CriarFarmaceuticoRequest;
import br.edu.ufape.hvu.sfar.farmaceutico.dto.FarmaceuticoPerfilResponse;

class FarmaceuticoMapperTest {

    private final FarmaceuticoMapper mapper = new FarmaceuticoMapper();

    @Test
    void deveConverterCriarRequestParaEntidadeNormalizandoCampos() {
        CriarFarmaceuticoRequest request = new CriarFarmaceuticoRequest(
                "  Ana Paula Silva  ",
                "  Ana.Silva@HVU.edu.br  ",
                "  123.456.789-00  ",
                "  (87) 99999-8888  ",
                "  crf-pe 9876  ",
                "senhaSegura"
        );

        Farmaceutico entity = mapper.toEntity(request, "kc-user-1");

        assertThat(entity.getNome()).isEqualTo("Ana Paula Silva");
        assertThat(entity.getEmail()).isEqualTo("ana.silva@hvu.edu.br");
        assertThat(entity.getCpf()).isEqualTo("123.456.789-00");
        assertThat(entity.getTelefone()).isEqualTo("(87) 99999-8888");
        assertThat(entity.getCrf()).isEqualTo("CRF-PE 9876");
        assertThat(entity.getUserId()).isEqualTo("kc-user-1");
        assertThat(entity.getDeleted()).isFalse();
    }

    @Test
    void deveAtualizarEntidadePreservandoIdEUserId() {
        Farmaceutico entity = new Farmaceutico();
        entity.setId(42L);
        entity.setUserId("kc-original");
        entity.setCpf("111.222.333-44");

        AtualizarFarmaceuticoRequest request = new AtualizarFarmaceuticoRequest(
                "  Ana Atualizada  ",
                "  NOVO@HVU.EDU.BR ",
                "   ",
                " crf-pe 1111 "
        );

        mapper.updateEntity(request, entity);

        assertThat(entity.getId()).isEqualTo(42L);
        assertThat(entity.getUserId()).isEqualTo("kc-original");
        assertThat(entity.getCpf()).isEqualTo("111.222.333-44");
        assertThat(entity.getNome()).isEqualTo("Ana Atualizada");
        assertThat(entity.getEmail()).isEqualTo("novo@hvu.edu.br");
        assertThat(entity.getTelefone()).isNull();
        assertThat(entity.getCrf()).isEqualTo("CRF-PE 1111");

        FarmaceuticoPerfilResponse response = mapper.toPerfilResponse(entity);
        assertThat(response.id()).isEqualTo(42L);
        assertThat(response.crf()).isEqualTo("CRF-PE 1111");
    }
}
