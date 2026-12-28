# Plano de Ação — Entrega Final Pré-Produção (GestãoHVU e Módulo SFAR)

> Histórico das fases concluídas (`[EP01]`–`[EP10]`, Fase 5 de Autonomia Operacional e refinamentos até `V47`) removido após conclusão e merge em `develop`.
> Este plano reúne em uma **lista única** todos os novos requisitos obrigatórios, bugs/ressalvas da [Validação da Equipe de Testes do LMTS](https://docs.google.com/document/d/1gGfLs2OV1Vg4RlKY8hKDEbcU7zz81QNI1wEN6LYq674/edit) (excluídos os 9 itens `✅` sem apontamentos), pontos ainda não testados, o checklist de virada para produção e o **Plano Técnico Detalhado** (causa raiz, migration `V48`, arquivos afetados e plano de testes).

### Panorama Geral (55 itens no roteiro original de QA)
| Seção | Total | ✅ Passou (sem apontamentos — removidos) | ✅ Passou com apontamento | ⚠️ Com bugs / ressalvas | ❌ Falhou | ⬜ Não preenchido (não testado) |
|---|---:|---:|---:|---:|---:|---:|
| **1. Fluxo Clínico / Legado, Navegação e Meu Perfil (HVU)** | 13 | 2 | 0 | 10 | 1 | 0 |
| **2. SFAR — Perfil Médico / Solicitante** | 18 | 3 | 1 | 5 | 1 | 8 |
| **3. SFAR — Perfil Farmacêutico** | 24 | 4 | 0 | 10* | 1 | 9 |
| **Total** | **55** | **9** | **1** | **25** | **3** | **17** |

*\*O item de Gestão da Equipe Farmacêutica (`/sfar/farmaceutico/equipe`) não veio com ícone no título no documento, mas registrou 5 bugs de validação.*

---

## Lista Única de Afazeres Pré-Produção

- [x] **[Requisito Novo — Fracionamento de Frascos/Ampolas]** Permitir informar o volume/conteúdo de cada frasco/ampola no lote (ex.: lote de dipirona com `10 mL` por frasco), permitir que o médico solicite quantidade fracionada (ex.: `5 mL`), controlar na dispensação pelo farmacêutico exatamente qual frasco/lote de `10 mL` está sendo usado e o saldo restante de `5 mL` disponível para próximas solicitações, exibir no estoque quantos `mL` (ou unidade fracionada) restam por frasco/lote, permitir ajuste/correção de estoque tanto na unidade fracionada (`mL`) quanto na quantidade de frascos, e atualizar tudo que for relacionado (histórico de movimentações, histórico/detalhe de solicitações, devoluções/conferência, relatórios, inventário e PDFs).
- [x] **[Requisito Novo — Contingência sem Suspensão]** Remover a suspensão de solicitação de contingência para médicos, deixando a criação de contingência sempre aberta para o médico assim como para o farmacêutico — diferenciando apenas que a contingência registrada pelo médico exige confirmação/comprovação do farmacêutico para ficar regularizada.
- [x] **[Requisito Novo — Separação Geral × Controlados]** Garantir separação estrita no frontend e no backend: **Solicitação Geral** só deve ter acesso a itens normais (não controlados) e **Solicitação de Controlados** só deve ter acesso a medicamentos controlados (ex.: 1 algodão + 1 luva em Solicitação Geral; 1 medicamento controlado em Solicitação de Controlados).
- [x] **[SFAR — Crítico]** Corrigir inversão dos campos `dataCriacao` ↔ `dataHoraOcorrencia` em solicitações (impacta Geral, Kit Cirúrgico, Contingência Médico, Contingência Farmacêutico e os 2 PDFs A4).
- [x] **[SFAR — Validação]** Corrigir inconsistências na Gestão da Equipe Farmacêutica (`/sfar/farmaceutico/equipe`): padronizar senha mínima para 8 caracteres em todos os fluxos e validar na edição telefone, e-mail, CRF e nome completo.
- [x] **[SFAR — Filtro]** Corrigir filtro de datas em `/sfar/farmaceutico/solicitacoes`: impedir `GET` imediato com HTTP `400` quando `dataInicio > dataFim` e corrigir máscara parcial residual ao limpar inputs nativos de data.
- [x] **[SFAR — PDF NF]** Corrigir o modal **Visualizar PDF** em `/sfar/farmaceutico/notas-entrada` (headers Spring Security/CORS + renderização de blob PDF com fallback).
- [x] **[SFAR — UI/Fluxo]** Corrigir rótulo `"Observações do Médico"` (e botão Cancelar/texto de solicitante) no formulário de contingência do farmacêutico (`/sfar/farmaceutico/contingencia`).
- [x] **[SFAR — UI/Fluxo]** Ocultar o botão `Confirmar Recebimento` no detalhe do médico (`/sfar/medico/solicitacoes/[id]`) quando o kit cirúrgico já tiver sido devolvido.
- [x] **[SFAR — UI/Fluxo]** Ocultar o selo amarelo de `"Contingência — Aguardando Comprovação da Farmácia"` quando a solicitação estiver `Cancelada` ou `Vencida não retirada`.
- [x] **[SFAR — UI/Fluxo]** Exibir a observação de cada item na coluna **Composição** da tabela principal em `/sfar/farmaceutico/modelos-kit`.
- [x] **[HVU — Crítico]** Corrigir a seção **Numeração do Prontuário** em `/updateMeuPerfil/4` (Secretário): expor `GET` do estado atual do contador, exibir o valor já configurado e bloquear edição na UI quando já definido.
- [x] **[HVU — Formulário]** Corrigir máscaras de CPF e Telefone em `/createMedico` ao colar valores de uma vez (e corrigir `event.preventDefault()` / duplo submit).
- [x] **[HVU — Agendamentos]** Corrigir `/agendamentosSemana` e `/agendamentosDia`: permitir ao **Secretário** agendar diretamente numa vaga aberta via `POST /api/v1/agendamento/vaga/{idVaga}`, eliminar `"Tutor: Não há"` / flash durante carregamento e corrigir recorte do modal de exclusão pela sidebar. *(Regra confirmada: **médico NÃO cria agendamento**, nem de retorno nem especial.)*
- [x] **[HVU — Fuso Horário]** Corrigir diferença de fuso (-1 dia) na data de nascimento em `/getAgendamentoByMedicoById/[id]`.
- [x] **[HVU — Consultas e Fichas]** Corrigir `/getConsultaById/[id]` (carregar fichas reais do animal + botão adicionar ficha + typo `"Próxima consulta"`), `/updateConsulta/[id]` (corrigir `encaminhamento` como `Especialidade` eliminando `GET /api/v1/medico` `403` e `GET /api/v1/medico/1` `404`), `/createConsulta/[id]` (persistir `Especialidade` e limpar erro de idade ao digitar), assinatura eletrônica na tela nos 9 subcomponentes multi-step (exibir o criador da ficha) e exibir `codigoProntuario` em `/getAllConsultas/[id]`.
- [x] **[HVU — Busca de Pacientes]** Ampliar `GET /api/v1/animal/pacientes` e as telas `/pacientesByMedico` e `/pacientesBySecretario` para retornar e filtrar também por **número de prontuário** e **nome do tutor** (com normalização de acentos em ambas).
- [x] **[HVU — PDF de Ficha]** Corrigir `Vermifugação:` / `Ectoparasitos:` imprimindo `em Invalid date`, eliminar duplicação `CRMV CRMV-...` nos 15 PDFs e assinaturas em tela, e estabilizar a exibição do botão `Baixar PDF` em `UpdateMedicoRetorno`.
- [x] **[HVU — Meu Perfil Secretário + Seeders]** Tratar `numero: 0` em `MeuPerfil` / `UpdateMeuPerfil` e atualizar todos os seeders (legados HVU + `FarmaceuticoSfarSeeder`) para gerar CPFs brasileiros válidos (módulo 11), telefones `pt-BR` de 11 dígitos e endereços consistentes.
- [x] **[Layout — Barra Lateral]** Corrigir sobreposição da barra lateral retrátil (`260px` / `72px`) sobre a borda esquerda do conteúdo em SFAR e HVU (lifecycle da classe `hvu-has-sidebar`, `min-width: 0` em flex containers e remoção de larguras rígidas `1200px`/`1100px` e `margin: 5em` no HVU).
- [x] **[Layout — Toasts e Tabelas]** Reposicionar `ToastContainer` (evitando recorte à direita em `1015px` e sobreposição sobre `Notificações`) e otimizar a tabela de `/sfar/farmaceutico/notas-entrada` em `1015px`.
- [ ] **[QA — Validar pendente]** Testar `/lapa/meuPerfil/[id]`, `/lapa/updateMeuPerfil/[id]` e bloqueio `403` na SFAR para os perfis `patologista` e `admin_lapa`.
- [ ] **[QA — Validar pendente]** Testar banner automático de feriado/recesso, fim de semana e fora do expediente em `/sfar/medico` e `/sfar/farmaceutico`.
- [ ] **[QA — Validar pendente]** Testar o fluxo de **Primeiro Acesso Autenticado pelo Keycloak** (`/primeiro-acesso`).
- [ ] **[QA — Validar pendente]** Testar gestão autônoma de **Médicos e Solicitantes** (`/sfar/farmaceutico/medicos`) e o escopo **Somente Farmácia** no login do médico.
- [ ] **[QA — Validar pendente]** Testar demais rotas exclusivas do farmacêutico + chamadas diretas de API para bloqueio `403` ao perfil `medico`, e alteração da própria senha pelo médico em Meu Perfil (sem SMTP).
- [ ] **[QA — Validar pendente]** Testar modos *Sem paciente* e *Paciente avulso* em Solicitação Geral, modos *Sem paciente* e *Cadastrado* em Kit Cirúrgico, **Requisição de Medicamentos Controlados**, **Repetir solicitação anterior**, histórico/filtros/timeline e cancelamento pelo médico.
- [ ] **[QA — Validar pendente]** Testar CRUD completo de **Fornecedores**, **Produtos** (com autocompletar dinâmico) e **Acesso Físico**.
- [ ] **[QA — Validar pendente]** Testar **Entrada avulsa de estoque/lote**, **Análise de Estoque** (4 KPIs, busca e filtros), situação/validade/inventário (unidades e fracionado em `mL`), movimentações, ociosos/inservíveis, baixa especial e concorrência.
- [ ] **[QA — Validar pendente]** Testar **Configurações Operacionais** (`/sfar/farmaceutico/configuracoes`), cancelamento automático por não retirada no prazo e levantamento de suspensão em devolução de kit em atraso.
- [ ] **[Virada Produção]** Criar no Keycloak de produção (realm `lmts`) a realm role `farmaceutico` e a 1ª conta de farmacêutico para conclusão cadastral em `/primeiro-acesso`.
- [ ] **[Virada Produção]** Garantir no Docker Compose / `.env` de produção o volume persistente `sfar_nf_pdfs` em `/var/lib/hvu/sfar/notas-fiscais`, `SFAR_STORAGE_NF_DIR=/var/lib/hvu/sfar/notas-fiscais` e `SFAR_SCHEDULER_ENABLED=true`.
- [ ] **[Virada Produção]** Validar homologação após esta entrega final e realizar o merge `develop` → `main`.

---

## Plano Técnico Detalhado de Execução (Exclui `[QA — Validar pendente]` e `[Virada Produção]`)

### Premissas e Restrições Obrigatórias
- **Migrations Flyway (`ddl-auto: validate`):** a migration mais recente aplicada em `develop` é **`V47__refinamentos_operacionais_sfar.sql`**. Nenhuma migration de `V1` a `V47` será editada. Toda mudança de schema entrará em **`V48__controle_fracionado_e_prontuario_inicial.sql`** (100% retrocompatível com tabelas já populadas em produção).
- **Regra HVU inviolável:** **médico NÃO cria agendamento** (nem de retorno nem especial). As restrições `@PreAuthorize("hasAnyRole('SECRETARIO', 'TUTOR')")` em `AgendamentoController` e `@PreAuthorize("hasRole('SECRETARIO')")` em `VagaController` permanecem intactas.
- **Zero regressão:** não quebrar `Medico`, `Animal`, `Ficha`, `Consulta`, `Agendamento`, histórico, relatórios ou PDFs existentes.
- **Sem `application.yml`/`.env` em commit** e **zero emojis/artigos** na UI da SFAR.

---

### Fase 1 — Migration `V48` e Modelagem do Controle Fracionado (`[Requisito Novo #1]`)

#### 1.1 Migration `back/src/main/resources/db/migration/V48__controle_fracionado_e_prontuario_inicial.sql`
1. **Tabela `produto` (catálogo com suporte opcional a fracionamento):**
   - `ADD COLUMN IF NOT EXISTS fracionavel BOOLEAN NOT NULL DEFAULT FALSE;`
   - `ADD COLUMN IF NOT EXISTS conteudo_por_unidade NUMERIC(12, 3);` *(ex.: `10.000` mL por frasco; padrão pré-preenchido nos lotes)*
   - `ADD COLUMN IF NOT EXISTS unidade_conteudo VARCHAR(30);` *(ex.: `"mL"`, `"mg"`, `"g"`, `"UI"`, `"gotas"`)*
   - `CHECK` retrocompatível: quando `fracionavel = TRUE`, `conteudo_por_unidade > 0` e `unidade_conteudo IS NOT NULL`.
2. **Tabela `sfar_lote` (rastreamento exato de frascos fechados + frasco aberto em uso por lote):**
   - `ADD COLUMN IF NOT EXISTS conteudo_por_unidade NUMERIC(12, 3);` *(snapshot editável no lote — permite Lote A com `10 mL/frasco` e Lote B com `20 mL/frasco` do mesmo medicamento)*
   - `ADD COLUMN IF NOT EXISTS unidade_conteudo VARCHAR(30);` *(snapshot da unidade fracionada do lote, ex.: `"mL"`)*
   - `ADD COLUMN IF NOT EXISTS conteudo_aberto_atual NUMERIC(12, 3) NOT NULL DEFAULT 0;` *(saldo restante no frasco aberto, ex.: `5.000` mL restantes de um frasco de `10 mL`)*
   - Constraints: `CHECK (conteudo_por_unidade IS NULL OR conteudo_por_unidade > 0)` e `CHECK (conteudo_aberto_atual >= 0 AND (conteudo_por_unidade IS NULL OR conteudo_aberto_atual < conteudo_por_unidade))`.
   - **Lotes já existentes no banco:** ficam automaticamente com `conteudo_por_unidade = NULL`, `unidade_conteudo = NULL` e `conteudo_aberto_atual = 0` (100% retrocompatível).
3. **Colunas de quantidade/saldo fracionáveis (`INTEGER` → `NUMERIC(12, 3)`, lossless no PostgreSQL):**
   - `sfar_movimentacao_estoque`: alterar `quantidade`, `saldo_anterior`, `saldo_posterior` para `NUMERIC(12, 3)` + `ADD COLUMN IF NOT EXISTS unidade_movimentada VARCHAR(30)`.
   - `sfar_item_solicitacao`: alterar `quantidade_solicitada`, `quantidade_dispensada`, `quantidade_devolvida`, `quantidade_descartada` para `NUMERIC(12, 3)`.
   - `sfar_dispensacao_item`: alterar `quantidade_dispensada` para `NUMERIC(12, 3)`.
   - `sfar_reserva_kit_item`: alterar `quantidade_reservada` para `NUMERIC(12, 3)`.
   - `sfar_modelo_kit_item`: alterar `quantidade_padrao` para `NUMERIC(12, 3)`.
   - `sfar_devolucao_item_medico`: alterar `quantidade_informada` para `NUMERIC(12, 3)`.
   - `sfar_conferencia_devolucao_item`: alterar `quantidade` para `NUMERIC(12, 3)`.
4. **Tabela `contador_prontuario` (suporte à correção do Bug HVU Crítico):**
   - `ADD COLUMN IF NOT EXISTS valor_inicial INTEGER;` *(armazena o valor inicial configurado pelo secretário para exibição somente leitura mesmo após geração de prontuários)*.

#### 1.2 Regras de Domínio do Fracionamento (`Lote.java` + `Produto.java` + Serviços SFAR)
- **Saldo canônico do lote:**
  - Produto **não-fracionável** (`!lote.isFracionavel()`):
    - Operações exigem quantidade inteira (`qtd.stripTrailingZeros().scale() <= 0`).
    - Saldo disponível = `BigDecimal.valueOf(quantidadeAtual)`.
    - `ESGOTADO` quando `quantidadeAtual == 0`.
  - Produto **fracionável** (`lote.isFracionavel()` — `conteudoPorUnidade != null && conteudoPorUnidade > 0`):
    - **Unidade de movimentação/solicitação/dispensação:** `unidadeConteudo` (ex.: `mL`).
    - **Saldo total disponível em conteúdo:**
      $$\text{saldoTotalConteudo} = (\text{quantidadeAtual} \times \text{conteudoPorUnidade}) + \text{conteudoAbertoAtual}$$
    - **Débito (`debitarParaConsumo(BigDecimal qtd)` / `debitarParaBaixaEspecial(BigDecimal qtd)`):**
      - Valida `qtd > 0` e `qtd <= saldoTotalConteudo`.
      - Consome primeiro o `conteudoAbertoAtual` (priorizando o frasco já aberto); para o restante, calcula quantos frascos fechados precisam ser abertos:
        - `novoTotal = saldoTotalConteudo - qtd`
        - `quantidadeAtual = floor(novoTotal / conteudoPorUnidade)` (frascos fechados restantes)
        - `conteudoAbertoAtual = novoTotal - (quantidadeAtual * conteudoPorUnidade)` (sobra no frasco aberto, sempre `0 <= sobra < conteudoPorUnidade`).
      - Exemplo: Lote com `3` frascos fechados de `10 mL` (`0 mL` abertos, `30 mL` totais) → dispensa `5 mL` → `2` frascos fechados + `5 mL` abertos (`25 mL` totais). Próxima dispensação de `5 mL` consome o aberto → `2` frascos fechados + `0 mL` abertos (`20 mL` totais).
    - **Estorno / Devolução (`estornarConsumo(BigDecimal qtd)`):**
      - `novoTotal = saldoTotalConteudo + qtd` → normaliza em `(quantidadeAtual, conteudoAbertoAtual)` respeitando `0 <= conteudoAbertoAtual < conteudoPorUnidade`.
    - **Ajuste de Inventário (`ajustarSaldoFracionado(int novosFrascosFechados, BigDecimal novoConteudoAberto, BigDecimal novoConteudoPorUnidadeOpcional)`):**
      - Permite ajustar quantidade de frascos fechados, saldo em `mL` do frasco aberto (e opcionalmente corrigir o volume por frasco se digitado errado, desde que `novoConteudoAberto < conteudoPorUnidade`), gerando `MovimentacaoEstoque` (`AJUSTE_INVENTARIO`) com `saldoAnterior` e `saldoPosterior` em `unidadeConteudo` e observação detalhada (`"X frascos (Y mL) + Z mL abertos"`).
    - **Situação `ESGOTADO`:** `quantidadeAtual == 0 && conteudoAbertoAtual.compareTo(BigDecimal.ZERO) == 0`.
    - **Valor total atual:** `valorUnitarioCompra * (saldoTotalConteudo / conteudoPorUnidade)` (`HALF_UP`, 2 casas).
    - **Alerta de estoque mínimo:** compara total de unidades equivalentes (`saldoTotalConteudo / conteudoPorUnidade`) contra `produto.estoqueMinimo`.
- **Arquivos Backend impactados:**
  - `produto/`: `Produto.java`, `CriarProdutoRequest.java`, `AtualizarProdutoRequest.java`, `ProdutoResumoResponse.java`, `ProdutoDetalheResponse.java`, `ProdutoOptionResponse.java`, `ProdutoMapper.java`, `ProdutoService.java`, `ProdutoRepository.java`.
  - `estoque/`: `Lote.java`, `MovimentacaoEstoque.java`, `LoteRepository.java` (atualizar `listarDisponiveisFefo` para `l.quantidadeAtual > 0 OR l.conteudoAbertoAtual > 0` e ordenar priorizando `CASE WHEN l.conteudoAbertoAtual > 0 THEN 0 ELSE 1 END, l.dataValidade ASC`, favorecendo uso do frasco já aberto no mesmo vencimento), `EstoqueService.java`, `NotaEntradaService.java`, `EstoqueMapper.java`, DTOs (`ItemNotaEntradaRequest`, `RegistrarEntradaAvulsaRequest`, `AjusteInventarioRequest`, `BaixaEspecialLoteRequest`, `LoteEstoqueResumoResponse`, `LoteDisponivelOptionResponse`, `MovimentacaoResumoResponse`, `NotaEntradaDetalheResponse`).
  - `solicitacao/`: `ItemSolicitacao.java`, `DispensacaoItem.java`, `ReservaKitItem.java`, `ModeloKitItem.java`, `DevolucaoItemMedico.java`, `ConferenciaDevolucaoItem.java`, `SolicitacaoService.java`, `ModeloKitService.java`, `SolicitacaoMapper.java`, `ItemSolicitacaoRepository.java`, DTOs (`ItemSolicitacaoCreateRequest`, `DispensarItemRequest`, `RegistrarDevolucaoMedicoRequest`, `ConferirDevolucaoRequest`, `ItemSolicitacaoDetalheResponse`, `DispensacaoItemResponse`, `ConferenciaDevolucaoItemResponse`, `ModeloKitItemRequest`, `ModeloKitItemResponse`).
  - `relatorio/`: `RelatorioSfarService.java`, `RelatorioMovimentacaoItemResponse.java`, `RelatorioDevolucaoItemResponse.java`, `RelatorioControladosResponse.java`, `RelatorioSolicitacoesResponse.java` (trocar agregações de `int`/`long` para `BigDecimal` + incluir `unidadeConteudo`/`conteudoPorUnidade`/`conteudoAbertoAtual` no inventário e extratos).
- **Arquivos Frontend impactados:**
  - `produto/`: `ProdutoFormModal.js` (checkbox *"Produto fracionável por volume/conteúdo (ex.: mL por frasco)"* + inputs `Conteúdo por unidade` e `Unidade do conteúdo` com `<datalist>` `mL, mg, g, UI, gotas`), `ProdutosManager.js`, `produtoUtils.js`.
  - `estoque/`: `NovaNotaEntradaForm.js` e `EntradaAvulsaModal.js` (exibir/permitir preencher ou ajustar `Conteúdo por frasco/unidade` no lote quando fracionável, mostrando total de entrada ex.: `5 frascos × 10 mL = 50 mL`), `NotasEntradaManager.js`, `AnaliseEstoqueManager.js` (exibir na tabela de lotes `2 frascos (10 mL) + 5 mL abertos = 25 mL`, modal de **Ajuste de Inventário** com inputs para frascos fechados + mL abertos + opção de corrigir capacidade do frasco, modal de **Baixa Especial** aceitando `mL`, aba de **Movimentações** exibindo unidade exata `mL` / `UN`), `estoqueUtils.js`.
  - `solicitacao/`: `NovaSolicitacaoGeralForm.js`, `NovaSolicitacaoEspecialForm.js`, `ModelosKitManager.js` (solicitar em `mL` com `step="any"`/`0.1` para fracionáveis e `step="1"` para inteiros, deixando a unidade explícita no input), `SolicitacaoDetalheView.js` (na dispensação FEFO, exibir em cada lote: *"Lote L1 — 1 frasco aberto (5 mL) + 2 fechados (10 mL) = 25 mL disp."* + cálculo em tempo real *"Após dispensar 5 mL: sobram 20 mL (2 fechados)"*!), `RegistrarDevolucaoMedicoForm.js`, `ConferenciaDevolucaoManager.js`, `solicitacaoUtils.js`.
  - **PDFs e Relatórios:** `front/src/sfar/solicitacao/utils/kitDocumentosPdf.js` (exibir quantidades com unidade `mL` e detalhamento do lote fracionado nos 2 PDFs A4), `front/src/sfar/relatorio/components/RelatoriosSfarManager.js` (tabelas, CSV e PDF A4 de Movimentações, Devoluções, Livro de Controlados e Inventário Físico exibindo frascos fechados, volume por frasco, saldo aberto em `mL` e saldo total em `mL`).

---

### Fase 2 — Requisitos Novos #2 e #3 + Todos os Bugs da SFAR

1. **Contingência sempre aberta para o médico (`[Requisito Novo #2]`):**
   - **Backend:**
     - `SolicitacaoService.java:453-459`: remover a verificação `findContingenciasVencidasPorMedico` e a exceção de suspensão em `abrirSolicitacaoContingencia`.
     - `SolicitacaoService.java:154-164` (`consultarRestricoesPorMedicoId`): retornar sempre `suspensoContingencia = false` e `protocolosContingenciaAtrasados = List.of()` (preservando intacta a suspensão de **Kit Cirúrgico** por devolução atrasada!).
     - `SolicitacaoService.java:1345-1365` (`processarAlertasContingenciasVencidas`): tornar no-op (`return 0`), sem enviar notificação de suspensão de contingência.
     - `RelatorioSfarService.java:96, 103-109, 187`: manter `contingenciasSuspensas = 0` e contabilizar contingências aguardando comprovação em `contingenciasARegularizar`.
   - **Frontend:**
     - `front/pages/sfar/medico/index.js:90, 163-167`: remover flag/badge `Suspenso` do card de Contingência.
     - `front/src/sfar/solicitacao/components/NovaSolicitacaoEspecialForm.js:161-164, 317, 446-496, 1090`: remover bloqueio e banner vermelho de suspensão quando `isContingencia` (mantendo apenas quando `isKit && restricoes?.suspensoKitCirurgico`).

2. **Separação estrita Geral × Controlados (`[Requisito Novo #3]`):**
   - **Backend:**
     - `SolicitacaoService.java:1546-1567` (`validarECarregarProdutos`): trocar boolean único por política explícita (`APENAS_NORMAIS`, `APENAS_CONTROLADOS`, `AMBOS`):
       - `abrirSolicitacaoGeral` → `APENAS_NORMAIS` (rejeita qualquer item com `controleEspecial == true` com mensagem PT-BR clara orientando abrir Solicitação de Controlados).
       - `abrirSolicitacaoControlados` → `APENAS_CONTROLADOS` (rejeita qualquer item com `controleEspecial == false`).
       - `abrirKitCirurgico` → `AMBOS` (kits cirúrgicos continuam permitindo materiais/medicamentos comuns e controlados).
       - `abrirSolicitacaoContingencia` → respeitar `categoria` quando informada (`GERAL` → `APENAS_NORMAIS`; `MEDICAMENTOS_CONTROLADOS` → `APENAS_CONTROLADOS`; `null` → `AMBOS`).
       - `buscarUltimaParaRepetir`: filtrar itens compatíveis com a categoria alvo (`GERAL` só não-controlados; `MEDICAMENTOS_CONTROLADOS` só controlados).
   - **Frontend:**
     - `NovaSolicitacaoGeralForm.js:53, 108-145`: chamar `listarOpcoesProdutos({ controleEspecial: false })`, filtrar `handleRepetirAnterior` para `!p.controleEspecial` e remover o badge `"Controlado"` do carrinho Geral.
     - `NovaSolicitacaoEspecialForm.js:118, 127, 252-304`: quando `isControlados`, chamar `listarOpcoesProdutos({ controleEspecial: true })` e garantir filtro `p.controleEspecial` em `handleRepetirAnterior`.

3. **Inversão `dataCriacao` ↔ `dataHoraOcorrencia` (`[SFAR — Crítico]`):**
   - **Backend (`SolicitacaoMapper.java:166-167`):** corrigir ordem dos argumentos em `toDetalheResponse` para `(..., sol.getDataHoraOcorrencia(), sol.getDataCriacao(), ...)` alinhada a `SolicitacaoDetalheResponse.java:21-22`.
   - **Frontend:** em `SolicitacaoDetalheView.js:637` e `kitDocumentosPdf.js:277`, condicionar a exibição de `"Data/Hora da Ocorrência"` a `detalhe.contingencia && detalhe.dataHoraOcorrencia`.

4. **Validações da Equipe Farmacêutica (`[SFAR — Validação]`):**
   - **Backend:**
     - `CriarFarmaceuticoRequest.java:30-31`: alterar senha mínima de `6` para `8` (`@Size(min = 8, max = 128)`), padronizando com `RedefinirSenhaRequest`, `AlterarPropriaSenhaRequest` e `CriarMedicoSfarRequest`.
     - `CriarFarmaceuticoRequest.java`, `AtualizarFarmaceuticoRequest.java` e `CompletarPrimeiroAcessoFarmaceuticoRequest.java`: validar `nome` (mín. 3 chars, conter letras e não apenas números), `email` (regex com domínio e TLD válido + lowercase em `FarmaceuticoMapper`), `telefone` (quando preenchido, 10 ou 11 dígitos válidos com DDD) e `crf` (padrão válido ex.: `^CRF-[A-Z]{2}\s+\d{3,8}$`, sem aceitar `"123"`). Validar também CPF (11 dígitos com dígito verificador) em criação/primeiro acesso.
   - **Frontend (`farmaceuticoUtils.js` + `FarmaceuticoFormModal.js`):**
     - Alterar mínimo de senha para `8` (validação + placeholder).
     - Validar `nome` (mín. 3 chars, sem aceitar apenas números), `email` (com TLD + lowercase no payload), `telefone` (obrigatório ou se preenchido validar 10–11 dígitos com DDD válido + renderizar feedback de erro no campo em `FarmaceuticoFormModal.js:186-200`) e `crf` (padrão `CRF-UF 00000`).

5. **Filtro de datas em `/sfar/farmaceutico/solicitacoes` (`[SFAR — Filtro]`):**
   - `SolicitacoesListManager.js:82-117, 463-497`: antes de chamar a API, checar `if (dataInicio && dataFim && dataInicio > dataFim)` exibindo alerta inline sem disparar `GET` 400; manter `dateInputResetKey` incrementado ao clicar em `Limpar` (ou ao esvaziar) para remontar os `<input type="date">` nativos sem máscara parcial residual.

6. **Visualizador PDF de Nota de Entrada (`[SFAR — PDF NF]`):**
   - **Backend (`ResourceServerConfig.java:28-63`):** remover a chamada duplicada de `.cors(...)`, adicionar `.headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))` e adicionar `configuration.setExposedHeaders(List.of("Content-Disposition"))`.
   - **Frontend (`PdfViewerModal.js:29-32, 92-102`):** construir `new Blob([blob], { type: "application/pdf" })` antes de `URL.createObjectURL`, renderizar via `<object data={blobUrl} type="application/pdf">` com fallback embutido caso o navegador bloqueie PDF inline (botões diretos **"Abrir PDF em nova aba"** e **"Baixar PDF"** já em destaque no corpo do fallback e no cabeçalho).

7. **4 ajustes pontuais de UI/Fluxo SFAR:**
   - `NovaSolicitacaoEspecialForm.js:1035, 1076, 1082`: quando `isFarmaceutico`, exibir `"Observações da Farmácia"`, `"Registrado por: {usuario?.nome}"` e botão `Cancelar` voltando para `/sfar/farmaceutico/solicitacoes`.
   - `SolicitacaoDetalheView.js:458-474`: ocultar `Confirmar Recebimento` quando `detalhe.dataDevolucaoMedico` existir ou quando `detalhe.status === "CONFERENCIA_KIT"` (ou kit já concluído após devolução).
   - `SolicitacaoDetalheView.js:576-586`: não exibir badge amarelo `"Contingência — Aguardando Comprovação da Farmácia"` quando `detalhe.status` for `"CANCELADA"` ou `"VENCIDA_NAO_RETIRADA"`.
   - `ModelosKitManager.js:184`: exibir `i.observacao` na coluna **Composição** quando preenchida (ex.: `${i.produtoNome} (${qtd}${un}${i.observacao ? ` — ${i.observacao}` : ""})`).

---

### Fase 3 — Correções do HVU Legado + Seeders

1. **Prontuário inicial (`[HVU — Crítico]`):**
   - **Backend:**
     - `ContadorProntuario.java`: adicionar `private Integer valorInicial;` (mapeando a nova coluna `valor_inicial` da `V48`).
     - `CodigoProntuarioService.java`: preencher `contador.setValorInicial(valorInicial)` em `definirValorInicial(...)` e adicionar `@Transactional(readOnly = true) ContadorProntuario consultarContador()`.
     - `ContadorProntuarioResponse.java`: adicionar campo `Integer valorInicial` (mantendo `ultimoValor` e `valorInicialConfigurado` para retrocompatibilidade).
     - `Facade.java` + `AnimalController.java`: expor `@PreAuthorize("hasRole('SECRETARIO')") @GetMapping("animal/prontuario/valor-inicial")`.
   - **Frontend:**
     - `front/services/animalService.js`: adicionar `getConfiguracaoProntuario()`.
     - `front/src/components/UpdateMeuPerfil/index.js:84, 689-729`: buscar a configuração ao montar (quando `secretario`); se `valorInicialConfigurado === true`, exibir o valor configurado (ou `ultimoValor` como referência se legado pré-V48) em input `disabled` com badge *"Base já configurada"* e ocultar o botão de salvar.

2. **Seeders válidos + Meu Perfil Secretário (`[HVU — Meu Perfil Secretário + Seeders]`):**
   - **Backend (Seeders):**
     - Criar `back/src/main/java/br/edu/ufape/hvu/repository/seeders/SeederDataGenerator.java` gerando **CPF brasileiro válido** (11 dígitos + dígitos verificadores módulo 11 formatado `000.000.000-00`) e **telefone celular `pt-BR` válido** (`(81) 9####-####`).
     - Atualizar os 7 seeders legados (`UsuarioSeeder`, `SecretarioSeeder`, `MedicoSeeder`, `TutorSeeder`, `PatologistaSeeder`, `AdminLapaSeeder`, `EstagiarioSeeder`) para usar `Locale.forLanguageTag("pt-BR")`, CPF válido, telefone celular válido de 11 dígitos, `numero >= 1` e `bairro` real (corrigindo `UsuarioSeeder.java:38` que gravava `streetAddressNumber` em `bairro`).
     - Atualizar `FarmaceuticoSfarSeeder.java:45` trocando `"123.456.789-01"` por um CPF matematicamente válido.
   - **Frontend (`MeuPerfil/index.js` + `UpdateMeuPerfil/index.js`):**
     - Tratar `numero === 0` corretamente (`usuario.endereco?.numero != null && String(usuario.endereco.numero).trim() !== ""` — exibindo `"S/N"` em visualização e aceitando `"0"`/`"S/N"` no formulário sem converter `0` em `""` nem travar `validateForm`).
     - Em `UpdateMeuPerfil/index.js`: se o CPF ou telefone vindo do banco já era legado/inválido e o usuário não alterou esses campos, exibir aviso claro destacando exatamente o campo que precisa ser regularizado (sem travamento silencioso).

3. **Máscaras de CPF e Telefone em `/createMedico` (`[HVU — Formulário]`):**
   - `front/src/components/CreateMedico/index.js:94-109, 315-416`: substituir o `InputMask` em CPF e Telefone por inputs controlados com formatação pura baseada em dígitos (`replace(/\D/g, "")` — funcionando 100% em digitação e colagem com ou sem pontuação, suportando telefone de 10 e 11 dígitos), declarar `event` em `handleCreateMedico(event)` e remover `onClick={handleCreateMedico}` duplicado do `<button type="submit">`.

4. **Agendamentos em `/agendamentosSemana` e `/agendamentosDia` (`[HVU — Agendamentos]`):**
   - **Regra confirmada:** **NÃO** criar botão de agendamento/retorno para `MEDICO`.
   - `GetAllAgendamentoSemanaForm/index.js` + `ModalAgendamento/index.js`:
     - Ao clicar numa vaga **Disponível** (`!selectedVaga.agendamento`) como **Secretário**, exibir botão **"Agendar nesta vaga"** (redirecionando para o fluxo de agendamento vinculado ao `idVaga`, consumindo `POST /api/v1/agendamento/vaga/{idVaga}`, em vez de tentar `POST /api/v1/agendamento/especial` que falha com `400`).
     - Ao abrir o modal de vaga **Agendada**, introduzir estado `loadingTutor` exibindo `"Carregando..."` enquanto resolve `getTutorByAnimal(animalId)` (e em `GetAllAgendamentoDiaForm/index.js:46-54` aproveitar o `tutorData.nome` já carregado no `fetchData`), eliminando `"Tutor: Não há"` e o flash inicial.
   - `ExcluirButton/index.module.css:20-26` + `ModalAgendamento/index.module.css:3-25`: trocar `position: absolute; margin-left: -500px; width: 620px;` por overlay modal `position: fixed; inset: 0; z-index: 1100; display: flex; align-items: center; justify-content: center;` e elevar `ModalAgendamento` `.modalOverlay` para `z-index: 1050` (acima da `AppSidebar` `z-index: 1000`).

5. **Fuso horário em `/getAgendamentoByMedicoById/[id]` (`[HVU — Fuso Horário]`):**
   - `front/src/components/GetAgendamentoByMedicoById/index.js:64-68`: substituir `new Date(dateString).toLocaleDateString('pt-BR')` pelo parsing local de `YYYY-MM-DD` (idêntico a `GetAnimalByIdByMedico/index.js:70-78`).

6. **Consultas e Fichas (`[HVU — Consultas e Fichas]`):**
   - `GetConsultaById/index.js:147, 175, 225`: buscar as fichas reais do animal via `getFichasByAnimalId(consulta.animal.id)` (exibindo cards clicáveis + botão **"Adicionar nova ficha"** com `animalId`), e corrigir `"Próxima consula"` → `"Próxima consulta"`.
   - `UpdateConsulta/index.js:23, 46-69`: remover `useMedicoList()` (`403`) e `getMedicoById(consultaData.encaminhamento.id)` (`404`); usar `useEspecialidadeList()` para `consultaData.encaminhamento` (que é uma `Especialidade`!) e garantir `setLoading(false)` em `finally` mesmo quando `encaminhamento` for `null`.
   - `CreateConsulta/index.js:260, 300-325, 402-409`: incluir `especialidade` no snapshot salvo/restaurado do `localStorage` (`consultaFormData`) para não resetar ao voltar da criação de ficha, e limpar `errors[name]` dentro de `handleConsultaChange`.
   - **Assinatura eletrônica na tela nos 9 subcomponentes multi-step de ficha:** receber `medicoLogado` via prop do componente pai (que já resolve corretamente `fichaResponse.medico`) e remover o `useEffect` concorrente de `getCurrentUsuario()` nos 9 arquivos (`PosAnestesia`, `CardiologicoComplementar`, `ExameFisicoSistema`, `diagnosticoTratamento`, `DermatologicoFicha`, `ExameFisicoSistemaRetorno`, `NeurologicaDiagnostico`, `OrtopedicoPalpacao`, `ReabilitacaoIntegrativaTres`).
   - `HistoricoFichasAnimal/index.js`: buscar `getAnimalById(animalId)` para exibir cabeçalho resumido do animal com **Nome** e **Número de Prontuário (`codigoProntuario`)** em `/getAllConsultas/[id]`.

7. **Busca de Pacientes com Prontuário e Tutor (`[HVU — Busca de Pacientes]`):**
   - **Backend:**
     - `Animal.java`: adicionar relacionamento read-only `@ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "tutor_id", insertable = false, updatable = false) @JsonIgnore @ToString.Exclude private Tutor tutor;` (zero migration — coluna `animal.tutor_id` já existe desde `V1`, `@JsonIgnore` protege endpoints legados).
     - `PacienteFlatResponse.java`: adicionar ao final `String codigoProntuario, String tutorNome`.
     - `AnimalRepository.java`: incluir `LEFT JOIN a.tutor t` e projetar `a.codigoProntuario, t.nome` na mesma query JPQL (sem N+1).
   - **Frontend (`PacientesByMedico/index.js` + `PacientesBySecretario/index.js`):**
     - Aplicar normalização sem acentos (`NFD`) em ambas as telas, filtrar por `animalNome`, `racaNome`, `especieNome`, `codigoProntuario` e `tutorNome`, exibir prontuário/tutor na listagem e atualizar o placeholder da barra de busca.

8. **PDFs de Ficha Clínica (`[HVU — PDF de Ficha]`):**
   - Criar utilitário compartilhado `front/src/utils/fichaPdfFormatters.js` com:
     - `formatarCrmv(crmv)`: evita duplicar `"CRMV "` quando `crmv` já começa com `/^CRMV/i`.
     - `formatarDataOpcionalFicha(data)`: retorna `DD/MM/YYYY` somente se válida (nunca `"Invalid date"`).
   - Aplicar `formatarDataOpcionalFicha` em `ClinicaMedicaRetornoPDF.js:72-73`, `ClinicaMedicaPDF.js:79-80` e `ClinicaMedicaSilvestresPDF.js:63-64`.
   - Aplicar `formatarCrmv` nos **15 geradores de PDF** de ficha e nos respectivos blocos `.assinaturaSombreada` em tela.
   - Em `UpdateMedicoRetorno/index.js:209-226`: unificar controle de `loading` para só liberar renderização após `ficha` + `medicoLogado` carregarem, estabilizando o botão `Baixar PDF` desde a Página 1 em `modo=visualizar` e `modo=editar`.

---

### Fase 4 — Layout Global, Barra Lateral, Toasts e Responsividade (`[Layout]`)

1. **Lifecycle da `AppSidebar` + `_document.js` (`[Layout — Barra Lateral]`):**
   - `front/pages/_document.js:23-72`: usar `<style dangerouslySetInnerHTML={{ __html: ... }} />` (corrigindo o escape de `>` para `&gt;`), e adicionar `min-width: 0; width: 100%;` em `#__next`.
   - `front/src/components/AppSidebar/index.js:247-277`: adicionar atributo `data-hvu-sidebar="true"` no `<aside>`; no cleanup do `useEffect`, verificar via `requestAnimationFrame` se ainda existe outro `[data-hvu-sidebar="true"]` montado antes de remover `hvu-has-sidebar` do `document.body` — eliminando a race condition pós-login em `/sfar/farmaceutico` e trocas de página sem `_app.js`.
   - `front/src/sfar/shared/components/SfarLayout.module.css`: adicionar `min-width: 0; max-width: 100%;` em `.pageShell` e `.mainArea`.
   - `front/src/styles/styles.css:1-18`: adicionar `min-width: 0; max-width: 100%;` em `.divPai`, `.divCentral`, `.flexStyle`, e corrigir `@media (max-width: 979px)` de `max-width: 100vw` para `max-width: 100%`.
   - **Telas HVU com largura fixa que vazavam sob a sidebar:** substituir `width: 1200px` / `1100px` por `width: 100%; max-width: 1200px; box-sizing: border-box;` (e ajustar padding/overflow) em:
     - `PacientesBySecretario/index.module.css`
     - `GetPacienteById/index.module.css`
     - `GetAllAgendamentoDiaForm/index.module.css`
     - `GetAgendamentoByMedicoById/index.module.css`
     - `GetAnimalByIdByMedico/index.module.css`
     - `MeusAnimais/index.module.css`
     - `GetConsultaById/index.module.css` *(corrigindo também `min-width: 1200` sem `px`)*
     - `AgendamentosByMedico/index.module.css` *(removendo `width: 100%` + `margin-left/right: 5em` que estourava em `10em`)*
   - **Telas SFAR em `1280x800` / `1015px`:** garantir `min-width: 0; max-width: 100%;` nos containers de `SolicitacoesListManager`, `NovaSolicitacaoEspecialForm`, `SolicitacaoDetalheView` e `NotasEntradaManager`, e compactar paddings/truncamento de colunas na tabela de `NotasEntradaManager` para melhorar visualização em `1015px`.

2. **Toasts (`[Layout — Toasts e Tabelas]`):**
   - Em `SfarLayout.js:111-122` (e demais `ToastContainer` em `MeuPerfil/index.js`, `pages/index.js`, `pages/lapa/index.js`): alterar `position="bottom-right"` com `style={{ maxWidth: "min(360px, calc(100vw - 32px))" }}` — elimina definitivamente a sobreposição sobre o botão `Notificações` no canto superior direito e o corte na borda direita em `1015px`.

---

### Fase 5 — Cobertura de Testes e Validação Obrigatória

1. **Testes Backend (JUnit 5 + Testcontainers `postgres:16.0`):**
   - `FlywayIntegrationTest`: validar aplicação das `>= 48` migrations (incluindo colunas de fracionamento em `produto`, `sfar_lote`, `sfar_movimentacao_estoque`, `sfar_item_solicitacao`, `sfar_dispensacao_item`, `sfar_conferencia_devolucao_item` e `contador_prontuario.valor_inicial`).
   - **Fracionamento (Unitário + Integração):**
     - `EstoqueServiceTest` / `EstoqueIntegrationTest`: entrada de lote `3` frascos de `10 mL` (`30 mL`), débito de `5 mL` (`2` fechados + `5 mL` abertos), segundo débito de `5 mL` (`2` fechados + `0 mL` abertos), débito cruzando frasco (`7 mL` sobre `5 mL` abertos → abre novo frasco), estorno/devolução, ajuste de inventário em frascos + `mL`, bloqueio de decimal para produto não-fracionável, cálculo de valor total e alerta de estoque mínimo.
     - `SolicitacaoIntegrationTest`: fluxo completo médico solicita `5 mL` → farmacêutico dispensa `5 mL` do lote de `10 mL` → sobra `5 mL` usada em segunda solicitação → conferência de devolução fracionada → relatório/inventário refletindo `mL`.
   - **Contingência sem suspensão & Separação Geral × Controlados:**
     - `SolicitacaoEspecialEDevolucaoIntegrationTest`: médico consegue abrir nova contingência mesmo existindo contingência anterior ainda não comprovada (`suspensoContingencia == false`), mantendo `contingenciaRegularizada = false` até confirmação do farmacêutico; **kit cirúrgico atrasado continua suspendendo novos kits**; `POST /solicitacoes/geral` rejeita item `controleEspecial = true` (400) e `POST /solicitacoes/controlados` rejeita item `controleEspecial = false` (400).
   - **Bug `dataCriacao` ↔ `dataHoraOcorrencia`:**
     - `SolicitacaoIntegrationTest` + `SolicitacaoEspecialEDevolucaoIntegrationTest`: asserções explícitas em `SolicitacaoDetalheResponse` confirmando `dataCriacao != null && dataHoraOcorrencia == null` em Geral/Kit e `dataHoraOcorrencia == ocorrenciaInformada && dataCriacao != dataHoraOcorrencia` em Contingência retroativa.
   - **Validações Farmacêutico & PDF Headers:**
     - `FarmaceuticoIntegrationTest`: senha `< 8` rejeitada (400), edição com telefone/e-mail/CRF/nome inválidos rejeitada (400).
     - `EstoqueIntegrationTest`: `GET /api/v1/sfar/notas-entrada/{id}/pdf` retorna `X-Frame-Options: SAMEORIGIN` e `Content-Type: application/pdf`.
   - **HVU Legado & Seeders:**
     - `CodigoProntuarioIntegrationTest`: validar `GET /api/v1/animal/prontuario/valor-inicial` antes e depois de configurar (e `403` para não-secretário).
     - `AnimalServiceTest`: atualizar e validar `PacienteFlatResponse` com `codigoProntuario` e `tutorNome` (sem N+1).
     - Teste unitário de `SeederDataGenerator`: garantir geração de CPFs válidos (módulo 11) e telefones `pt-BR` de 11 dígitos.
     - `VagaAgendamentoIntegrationTest`: validar que `MEDICO` continua recebendo `403` em `POST /api/v1/agendamento/vaga/{id}` e `POST /api/v1/agendamento/especial`.
2. **Testes Frontend (`node --test` + build):**
   - Atualizar e expandir `produtoUtils.test.js`, `estoqueUtils.test.js`, `solicitacaoUtils.test.js`, `farmaceuticoUtils.test.js` e criar teste para `fichaPdfFormatters.js` (CRMV sem duplicação e datas vazias sem `Invalid date`).
3. **Validação final obrigatória antes do commit/PR:**
   - `cd back && sh ./mvnw test` (0 falhas)
   - `node --test front/src/sfar/**/utils/__tests__/*.test.js` (+ teste de `fichaPdfFormatters`)
   - `cd front && npm run build` (exit code `0`)
