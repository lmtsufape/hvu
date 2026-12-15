package br.edu.ufape.hvu.sfar.notificacao.application;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import br.edu.ufape.hvu.exception.IdNotFoundException;
import br.edu.ufape.hvu.exception.ResourceNotFoundException;
import br.edu.ufape.hvu.exception.types.auth.ForbiddenOperationException;
import br.edu.ufape.hvu.model.Usuario;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.Farmaceutico;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.FarmaceuticoRepository;
import br.edu.ufape.hvu.sfar.notificacao.domain.Notificacao;
import br.edu.ufape.hvu.sfar.notificacao.domain.NotificacaoRepository;
import br.edu.ufape.hvu.sfar.notificacao.domain.TipoReferenciaNotificacao;
import br.edu.ufape.hvu.sfar.notificacao.dto.ContadorNotificacoesResponse;
import br.edu.ufape.hvu.sfar.notificacao.dto.NotificacaoResumoResponse;
import br.edu.ufape.hvu.sfar.shared.integration.MedicoLookupPort;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class NotificacaoService {

    private final NotificacaoRepository notificacaoRepository;
    private final FarmaceuticoRepository farmaceuticoRepository;
    private final MedicoLookupPort medicoLookupPort;

    @Transactional
    public void notificarUsuario(
            Usuario destinatario,
            String titulo,
            String mensagem,
            TipoReferenciaNotificacao tipo,
            Long referenciaId) {
        notificarUsuario(destinatario, titulo, mensagem, tipo, referenciaId, false);
    }

    @Transactional
    public void notificarUsuario(
            Usuario destinatario,
            String titulo,
            String mensagem,
            TipoReferenciaNotificacao tipo,
            Long referenciaId,
            boolean deduplicarNaoLida) {
        if (destinatario == null) {
            return;
        }
        if (deduplicarNaoLida
                && referenciaId != null
                && notificacaoRepository.existsByDestinatarioIdAndTipoReferenciaAndReferenciaIdAndLidaFalse(
                        destinatario.getId(), tipo, referenciaId)) {
            return;
        }
        notificacaoRepository.save(Notificacao.criar(
                destinatario, titulo, mensagem, tipo, referenciaId, LocalDateTime.now()));
    }

    @Transactional
    public void notificarFarmaceuticos(
            String titulo,
            String mensagem,
            TipoReferenciaNotificacao tipo,
            Long referenciaId,
            boolean deduplicarNaoLida) {
        List<Farmaceutico> farmaceuticos = farmaceuticoRepository.findAll();
        LocalDateTime agora = LocalDateTime.now();
        for (Farmaceutico farma : farmaceuticos) {
            if (!farma.isAtivo() || Boolean.TRUE.equals(farma.getDeleted())) {
                continue;
            }
            if (deduplicarNaoLida
                    && referenciaId != null
                    && notificacaoRepository.existsByDestinatarioIdAndTipoReferenciaAndReferenciaIdAndLidaFalse(
                            farma.getId(), tipo, referenciaId)) {
                continue;
            }
            notificacaoRepository.save(Notificacao.criar(
                    farma, titulo, mensagem, tipo, referenciaId, agora));
        }
    }

    @Transactional(readOnly = true)
    public List<NotificacaoResumoResponse> listarMinhas(
            String userId,
            String status,
            String termo,
            int limite) {
        Usuario usuario = resolverUsuarioLogado(userId);
        String filtro = normalizarFiltroStatus(status);
        String pattern = (termo == null || termo.isBlank())
                ? ""
                : "%" + termo.trim().toLowerCase(Locale.ROOT) + "%";
        int max = Math.max(1, Math.min(limite, 200));
        return notificacaoRepository.pesquisarPorDestinatario(
                usuario.getId(), filtro, pattern, PageRequest.of(0, max));
    }

    @Transactional(readOnly = true)
    public ContadorNotificacoesResponse contarNaoLidas(String userId) {
        Usuario usuario = resolverUsuarioLogado(userId);
        return new ContadorNotificacoesResponse(
                notificacaoRepository.countByDestinatarioIdAndLidaFalse(usuario.getId()));
    }

    @Transactional
    public NotificacaoResumoResponse marcarComoLida(Long id, String userId) {
        Usuario usuario = resolverUsuarioLogado(userId);
        Notificacao notif = notificacaoRepository.findById(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Notificação"));
        if (notif.getDestinatario().getId() != usuario.getId()) {
            throw new ForbiddenOperationException("Você não pode alterar notificações de outro usuário.");
        }
        notif.marcarComoLida(LocalDateTime.now());
        Notificacao salva = notificacaoRepository.save(notif);
        return new NotificacaoResumoResponse(
                salva.getId(),
                salva.getDataCriacao(),
                salva.getTitulo(),
                salva.getMensagem(),
                salva.isLida(),
                salva.getLidaEm(),
                salva.getTipoReferencia(),
                salva.getReferenciaId()
        );
    }

    @Transactional
    public ContadorNotificacoesResponse marcarTodasComoLidas(String userId) {
        Usuario usuario = resolverUsuarioLogado(userId);
        notificacaoRepository.marcarTodasComoLidas(usuario.getId(), LocalDateTime.now());
        return new ContadorNotificacoesResponse(0L);
    }

    private Usuario resolverUsuarioLogado(String userId) {
        Optional<Farmaceutico> farma = farmaceuticoRepository.findByUserId(userId);
        if (farma.isPresent()) {
            return farma.get();
        }
        return medicoLookupPort.buscarEntidadePorUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário SFAR", "userId", userId));
    }

    private String normalizarFiltroStatus(String status) {
        if (status == null || status.isBlank()) {
            return "TODAS";
        }
        String upper = status.trim().toUpperCase(Locale.ROOT);
        if ("NAO_LIDAS".equals(upper) || "LIDAS".equals(upper)) {
            return upper;
        }
        return "TODAS";
    }
}
