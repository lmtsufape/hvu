package br.edu.ufape.hvu.sfar.configuracao.application;

import org.springframework.stereotype.Component;
import br.edu.ufape.hvu.sfar.configuracao.domain.ConfiguracaoSfar;
import br.edu.ufape.hvu.sfar.configuracao.domain.FeriadoSfar;
import br.edu.ufape.hvu.sfar.configuracao.dto.ConfiguracaoSfarResponse;
import br.edu.ufape.hvu.sfar.configuracao.dto.ExpedienteResumoResponse;
import br.edu.ufape.hvu.sfar.configuracao.dto.FeriadoSfarResponse;

@Component
public class ConfiguracaoSfarMapper {

    public ConfiguracaoSfarResponse toResponse(ConfiguracaoSfar entity) {
        return new ConfiguracaoSfarResponse(
                entity.getInicioManha(),
                entity.getFimManha(),
                entity.getInicioTarde(),
                entity.getFimTarde(),
                entity.getJanelaKitInicio(),
                entity.getJanelaKitFim(),
                entity.getDiasUteisRetirada(),
                entity.getDiasUteisProrrogacaoRetirada(),
                entity.getHorasUteisContingencia(),
                entity.getHorasAntecedenciaKit(),
                entity.getDiasUteisDevolucaoKit(),
                entity.getDiasAlertaVencimento(),
                entity.getDiasItemOcioso(),
                entity.getAtualizadoEm(),
                entity.getAtualizadoPor() != null ? entity.getAtualizadoPor().getNome() : null
        );
    }

    public ExpedienteResumoResponse toExpedienteResumo(
            ConfiguracaoSfar entity,
            boolean emExpedienteAgora,
            boolean diaUtilHoje,
            boolean feriadoOuRecessoHoje,
            String descricaoFeriadoHoje,
            String motivoForaExpediente,
            java.time.LocalDateTime proximoInicioExpediente) {
        return new ExpedienteResumoResponse(
                entity.getInicioManha(),
                entity.getFimManha(),
                entity.getInicioTarde(),
                entity.getFimTarde(),
                entity.getJanelaKitInicio(),
                entity.getJanelaKitFim(),
                entity.getDiasUteisRetirada(),
                entity.getHorasUteisContingencia(),
                entity.getHorasAntecedenciaKit(),
                entity.getDiasUteisDevolucaoKit(),
                emExpedienteAgora,
                diaUtilHoje,
                feriadoOuRecessoHoje,
                descricaoFeriadoHoje,
                motivoForaExpediente,
                proximoInicioExpediente
        );
    }

    public FeriadoSfarResponse toFeriadoResponse(FeriadoSfar entity) {
        return new FeriadoSfarResponse(
                entity.getId(),
                entity.getData(),
                entity.getDataFim() != null ? entity.getDataFim() : entity.getData(),
                entity.getDescricao(),
                entity.isRecorrenteAnual(),
                false
        );
    }
}
