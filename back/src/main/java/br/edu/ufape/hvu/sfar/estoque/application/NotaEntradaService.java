package br.edu.ufape.hvu.sfar.estoque.application;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import br.edu.ufape.hvu.exception.IdNotFoundException;
import br.edu.ufape.hvu.exception.ResourceNotFoundException;
import br.edu.ufape.hvu.exception.types.auth.ForbiddenOperationException;
import br.edu.ufape.hvu.sfar.estoque.domain.Lote;
import br.edu.ufape.hvu.sfar.estoque.domain.LoteRepository;
import br.edu.ufape.hvu.sfar.estoque.domain.MovimentacaoEstoque;
import br.edu.ufape.hvu.sfar.estoque.domain.MovimentacaoEstoqueRepository;
import br.edu.ufape.hvu.sfar.estoque.domain.NotaEntrada;
import br.edu.ufape.hvu.sfar.estoque.domain.NotaEntradaRepository;
import br.edu.ufape.hvu.sfar.estoque.domain.TipoMovimentacao;
import br.edu.ufape.hvu.sfar.estoque.dto.AtualizarNotaEntradaRequest;
import br.edu.ufape.hvu.sfar.estoque.dto.ItemNotaEntradaRequest;
import br.edu.ufape.hvu.sfar.estoque.dto.NotaEntradaDetalheResponse;
import br.edu.ufape.hvu.sfar.estoque.dto.NotaEntradaResumoResponse;
import br.edu.ufape.hvu.sfar.estoque.dto.RegistrarNotaEntradaRequest;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.Farmaceutico;
import br.edu.ufape.hvu.sfar.farmaceutico.domain.FarmaceuticoRepository;
import br.edu.ufape.hvu.sfar.fornecedor.domain.Fornecedor;
import br.edu.ufape.hvu.sfar.fornecedor.domain.FornecedorRepository;
import br.edu.ufape.hvu.sfar.produto.domain.Produto;
import br.edu.ufape.hvu.sfar.produto.domain.ProdutoRepository;
import br.edu.ufape.hvu.sfar.shared.domain.SfarDomainException;
import br.edu.ufape.hvu.sfar.shared.storage.NotaFiscalPdfStorage;
import br.edu.ufape.hvu.sfar.shared.storage.NotaFiscalPdfStorage.PdfArmazenado;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class NotaEntradaService {

    private final NotaEntradaRepository notaEntradaRepository;
    private final LoteRepository loteRepository;
    private final MovimentacaoEstoqueRepository movimentacaoRepository;
    private final FornecedorRepository fornecedorRepository;
    private final ProdutoRepository produtoRepository;
    private final FarmaceuticoRepository farmaceuticoRepository;
    private final NotaFiscalPdfStorage pdfStorage;
    private final EstoqueMapper mapper;

    @Transactional(readOnly = true)
    public List<NotaEntradaResumoResponse> pesquisar(
            String termo,
            Long fornecedorId,
            LocalDate dataInicio,
            LocalDate dataFim) {
        if (dataInicio != null && dataFim != null && dataInicio.isAfter(dataFim)) {
            throw new SfarDomainException("A data inicial não pode ser posterior à data final.");
        }
        String pattern = (termo == null || termo.isBlank())
                ? ""
                : "%" + termo.trim().toLowerCase(Locale.ROOT) + "%";
        return notaEntradaRepository.pesquisarResumo(pattern, fornecedorId, dataInicio, dataFim);
    }

    @Transactional(readOnly = true)
    public NotaEntradaDetalheResponse buscarPorId(Long id) {
        NotaEntrada nota = notaEntradaRepository.findByIdWithDetalhes(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Nota de Entrada"));
        List<Lote> lotes = loteRepository.findAllByNotaEntradaIdWithProduto(id);
        return mapper.toNotaDetalheResponse(nota, lotes);
    }

    @Transactional
    public NotaEntradaDetalheResponse registrar(
            RegistrarNotaEntradaRequest request,
            MultipartFile arquivoPdf,
            String farmaceuticoUserId) {
        if (request.dataRecebimento().isBefore(request.dataEmissao())) {
            throw new SfarDomainException("A data de recebimento não pode ser anterior à data de emissão da nota fiscal.");
        }

        Farmaceutico farmaceutico = buscarFarmaceuticoLogado(farmaceuticoUserId);
        Fornecedor fornecedor = fornecedorRepository.findById(request.fornecedorId())
                .orElseThrow(() -> new IdNotFoundException(request.fornecedorId(), "Fornecedor"));
        if (!fornecedor.isAtivo()) {
            throw new SfarDomainException("Não é possível registrar nota fiscal para um fornecedor inativo.");
        }

        String numeroNf = request.numeroNotaFiscal().trim().toUpperCase(Locale.ROOT);
        String serie = request.serie() == null ? "" : request.serie().trim().toUpperCase(Locale.ROOT);
        if (notaEntradaRepository.existsByFornecedorIdAndNumeroNotaFiscalIgnoreCaseAndSerieIgnoreCase(
                fornecedor.getId(), numeroNf, serie)) {
            throw new SfarDomainException(
                    "Já existe uma nota fiscal cadastrada com este número e série para o fornecedor selecionado.");
        }

        PdfArmazenado pdfSalvo = null;
        if (arquivoPdf != null && !arquivoPdf.isEmpty()) {
            pdfSalvo = pdfStorage.salvar(arquivoPdf);
            agendarLimpezaSeRollback(pdfSalvo.caminhoRelativo());
        }

        NotaEntrada nota = new NotaEntrada();
        nota.setFornecedor(fornecedor);
        nota.setFarmaceutico(farmaceutico);
        nota.setNumeroNotaFiscal(numeroNf);
        nota.setSerie(serie);
        nota.setDataEmissao(request.dataEmissao());
        nota.setDataRecebimento(request.dataRecebimento());
        nota.setValorTotal(request.valorTotal());
        nota.setProcessoVinculado(normalizarOpcional(request.processoVinculado()));
        nota.setAtesteTecnico(request.atesteTecnico().trim());
        nota.setObservacao(normalizarOpcional(request.observacao()));
        nota.setCriadoEm(LocalDateTime.now());
        if (pdfSalvo != null) {
            nota.anexarPdf(pdfSalvo.caminhoRelativo(), pdfSalvo.nomeOriginal());
        }

        NotaEntrada notaSalva = notaEntradaRepository.save(nota);
        LocalDate hoje = LocalDate.now();
        LocalDateTime agora = LocalDateTime.now();

        List<Lote> lotesCriados = new ArrayList<>();
        for (ItemNotaEntradaRequest item : request.itens()) {
            Produto produto = produtoRepository.findById(item.produtoId())
                    .orElseThrow(() -> new IdNotFoundException(item.produtoId(), "Produto"));
            if (!produto.isAtivo()) {
                throw new SfarDomainException(
                        "Não é possível dar entrada em produto inativo: " + produto.getNome() + ".");
            }

            Lote lote = Lote.criarNovo(
                    produto,
                    notaSalva,
                    item.numeroLote(),
                    item.fabricante(),
                    item.dataFabricacao(),
                    item.dataValidade(),
                    item.quantidade(),
                    item.valorUnitarioCompra(),
                    item.localizacaoArmazenamento(),
                    item.conteudoPorUnidade(),
                    item.unidadeConteudo(),
                    hoje);
            Lote loteSalvo = loteRepository.save(lote);
            lotesCriados.add(loteSalvo);

            java.math.BigDecimal saldoInicialMov = loteSalvo.getSaldoTotalConteudo();
            String detalheFracionado = loteSalvo.isFracionavel()
                    ? String.format("%d %s × %s %s",
                            loteSalvo.getQuantidadeInicial(),
                            produto.getUnidadeMedida(),
                            loteSalvo.getConteudoPorUnidade().stripTrailingZeros().toPlainString(),
                            loteSalvo.getUnidadeConteudo())
                    : null;
            String obsMov = notaSalva.getProcessoVinculado() != null
                    ? "Processo: " + notaSalva.getProcessoVinculado()
                            + (detalheFracionado != null ? " (" + detalheFracionado + ")" : "")
                    : detalheFracionado;

            MovimentacaoEstoque mov = MovimentacaoEstoque.registrar(
                    loteSalvo,
                    farmaceutico,
                    TipoMovimentacao.ENTRADA_NOTA,
                    saldoInicialMov,
                    java.math.BigDecimal.ZERO,
                    saldoInicialMov,
                    "Entrada via Nota Fiscal " + notaSalva.getNumeroNotaFiscal(),
                    obsMov,
                    notaSalva.getId(),
                    agora);
            movimentacaoRepository.save(mov);
        }

        return mapper.toNotaDetalheResponse(notaSalva, lotesCriados);
    }

    @Transactional
    public NotaEntradaDetalheResponse atualizarCabecalho(Long id, AtualizarNotaEntradaRequest request) {
        if (request.dataRecebimento().isBefore(request.dataEmissao())) {
            throw new SfarDomainException("A data de recebimento não pode ser anterior à data de emissão da nota fiscal.");
        }

        NotaEntrada nota = notaEntradaRepository.findByIdWithDetalhes(id)
                .orElseThrow(() -> new IdNotFoundException(id, "Nota de Entrada"));

        Fornecedor fornecedor = nota.getFornecedor();
        if (fornecedor.getId() != request.fornecedorId()) {
            fornecedor = fornecedorRepository.findById(request.fornecedorId())
                    .orElseThrow(() -> new IdNotFoundException(request.fornecedorId(), "Fornecedor"));
            if (!fornecedor.isAtivo()) {
                throw new SfarDomainException("Não é possível vincular a nota fiscal a um fornecedor inativo.");
            }
        }

        String numeroNf = request.numeroNotaFiscal().trim().toUpperCase(Locale.ROOT);
        String serie = request.serie() == null ? "" : request.serie().trim().toUpperCase(Locale.ROOT);
        if (notaEntradaRepository.existsByFornecedorIdAndNumeroNotaFiscalIgnoreCaseAndSerieIgnoreCaseAndIdNot(
                fornecedor.getId(), numeroNf, serie, id)) {
            throw new SfarDomainException(
                    "Já existe outra nota fiscal cadastrada com este número e série para o fornecedor selecionado.");
        }

        nota.atualizarCabecalho(
                fornecedor,
                numeroNf,
                serie,
                request.dataEmissao(),
                request.dataRecebimento(),
                request.valorTotal(),
                normalizarOpcional(request.processoVinculado()),
                request.atesteTecnico().trim(),
                normalizarOpcional(request.observacao())
        );

        NotaEntrada atualizada = notaEntradaRepository.save(nota);
        List<Lote> lotes = loteRepository.findAllByNotaEntradaIdWithProduto(id);
        return mapper.toNotaDetalheResponse(atualizada, lotes);
    }

    @Transactional
    public NotaEntradaDetalheResponse anexarPdf(Long notaId, MultipartFile arquivoPdf) {
        NotaEntrada nota = notaEntradaRepository.findByIdWithDetalhes(notaId)
                .orElseThrow(() -> new IdNotFoundException(notaId, "Nota de Entrada"));

        String caminhoAnterior = nota.getArquivoPdfPath();
        PdfArmazenado novoPdf = pdfStorage.salvar(arquivoPdf);
        agendarLimpezaSeRollback(novoPdf.caminhoRelativo());

        nota.anexarPdf(novoPdf.caminhoRelativo(), novoPdf.nomeOriginal());
        notaEntradaRepository.save(nota);

        if (caminhoAnterior != null && !caminhoAnterior.isBlank()
                && TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    pdfStorage.excluirSilenciosamente(caminhoAnterior);
                }
            });
        }

        List<Lote> lotes = loteRepository.findAllByNotaEntradaIdWithProduto(notaId);
        return mapper.toNotaDetalheResponse(nota, lotes);
    }

    @Transactional(readOnly = true)
    public PdfDownloadResult carregarPdf(Long notaId) {
        NotaEntrada nota = notaEntradaRepository.findById(notaId)
                .orElseThrow(() -> new IdNotFoundException(notaId, "Nota de Entrada"));
        if (!nota.possuiPdf()) {
            throw new ResourceNotFoundException("PDF da Nota Fiscal", "notaEntradaId", notaId);
        }
        Resource resource = pdfStorage.carregar(nota.getArquivoPdfPath());
        String nomeArquivo = (nota.getArquivoPdfNome() == null || nota.getArquivoPdfNome().isBlank())
                ? "nota-fiscal-" + nota.getNumeroNotaFiscal() + ".pdf"
                : nota.getArquivoPdfNome();
        return new PdfDownloadResult(resource, nomeArquivo);
    }

    private Farmaceutico buscarFarmaceuticoLogado(String userId) {
        Farmaceutico farmaceutico = farmaceuticoRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Farmacêutico", "userId", userId));
        if (!farmaceutico.isAtivo() || Boolean.TRUE.equals(farmaceutico.getDeleted())) {
            throw new ForbiddenOperationException("Sua conta de farmacêutico está inativa.");
        }
        return farmaceutico;
    }

    private void agendarLimpezaSeRollback(String caminhoRelativo) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status != STATUS_COMMITTED) {
                        pdfStorage.excluirSilenciosamente(caminhoRelativo);
                    }
                }
            });
        }
    }

    private String normalizarOpcional(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    public record PdfDownloadResult(Resource resource, String nomeArquivo) {
    }
}
