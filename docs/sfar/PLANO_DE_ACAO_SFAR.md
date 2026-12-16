# Plano de Ação — Módulo Farmácia Hospitalar (SFAR / GestãoHVU)

> Roteiro completo de especificação (Figma × UML × Resolução), Design System próprio do módulo, arquitetura DDD isolada, migrations incrementais, seeders profissionais e implementação do módulo **SFAR (Seção de Farmácia)** no **GestãoHVU**.

---

## 1. Visão Geral, Fontes de Verdade e Escopo

### Fontes de Verdade
1. **Regras de negócio:** [resolucao-sfar.md](file:///home/luishenrique/workspace/work/lmts/hvu/docs/sfar/resolucao-sfar.md) (Resolução do Conselho Hospitalar do HVU/UFAPE).
2. **Modelo de domínio:** [uml-sfar.drawio](file:///home/luishenrique/workspace/work/lmts/hvu/docs/sfar/uml-sfar.drawio) (12 entidades novas, 8 enums, integração com `Usuario`, `Medico` e `Animal`).
3. **Protótipos de baixa fidelidade (Figma):** [Protótipos de Baixa Fidelidade — SFAR](https://www.figma.com/design/M07wYTAqdINjrEuQqJGZIt/Prot%C3%B3tipos-de-Baixa-Fidelidade---SFAR?node-id=0-1) (`fileKey: M07wYTAqdINjrEuQqJGZIt`, validados pelo farmacêutico — inventário completo e reconciliação na Seção 8).
4. **Identidade visual vigente:** estilos reais do `/front` do GestãoHVU, evoluídos no **Design System SFAR** (Seção 7).
5. **Backlog oficial no GitHub (`lmtsufape/hvu`):** 10 épicos (`[EP01]`–`[EP10]`, `#937`–`#946`) e 90 sub-issues (`[SFAR-01]`–`[SFAR-70]` `#947`–`#1016` e `[SFAR-71]`–`[SFAR-90]` `#1020`–`#1039`), totalmente integrados como checklist rastreável na Seção 9 — prevalecendo sempre as decisões arquiteturais e de escopo fechadas neste plano.

### Decisões de Escopo Fechadas
- **Perfis de usuário na SFAR:** **somente `farmaceutico` (novo) e `medico` (já existente)**.
  - **Fora de escopo:** Chefia SFAR, Diretoria do HVU, Técnico e Servidor.
  - Todas as aprovações, análises técnicas, dispensações, prorrogações, liberações excepcionais, conferências de devolução, relatórios e gestão de estoque previstas na resolução ficam sob o perfil **`farmaceutico`**.
  - Todas as solicitações (geral, controlados, contingência, kit cirúrgico e envio de devolução) ficam sob o perfil **`medico`**.
- **Keycloak (`realm-export-dev.json`):** cadastrar a role `farmaceutico` e um usuário dev `farmaceutico` (`farmaceutico@farmaceutico.com`, role `["farmaceutico"]`) no mesmo padrão dos demais usuários do realm (`medico`, `secretario`, `tutor`, `patologista`, `admin_lapa`).
- **Nota Fiscal em PDF:** o upload do arquivo PDF da nota fiscal serve **exclusivamente para armazenar e visualizar/baixar depois** — **não** haverá leitura automática/extração de dados (OCR ou parser de PDF/XML).
- **Regra absoluta de Migrations:** o projeto usa `ddl-auto: validate` sobre PostgreSQL 16 em produção. **Toda criação ou alteração em qualquer entidade/model exige obrigatoriamente uma migration Flyway incremental correspondente (`V{n+1}__...sql`)**, retrocompatível e nunca editando migrations já aplicadas.

---

## 2. Estratégia de Isolamento Máximo em Relação ao Código Legado

### Por que NÃO criar `sfar-back/` e `sfar-front/` totalmente separados fora de `back/` e `front/`?
- **`back/Dockerfile`** compila a partir do diretório `back/` (`COPY . .` → `mvn clean install`). Código Java fora de `back/` quebraria o Docker e os workflows de deploy, além de impedir FKs e transações ACID entre `Farmaceutico extends Usuario`, `Solicitacao → Medico` e `Solicitacao → Animal`.
- **`front/`** (Next.js 13.5 Pages Router) compartilha autenticação Keycloak (`Bearer` token), sessão única do `medico` e build único.

### Arquitetura Escolhida: Isolamento Máximo no Topo de Cada Camada ("Modular Monolith")

| Camada | Localização Isolada | Regra de Fronteira |
|---|---|---|
| **Documentação** | `docs/sfar/` (na raiz do repo) | Centraliza `PLANO_DE_ACAO_SFAR.md` e documentação técnica do módulo. |
| **Backend** | `back/src/main/java/br/edu/ufape/hvu/sfar/` | Pacote raiz próprio em **DDD** para **todos** os agregados da farmácia (`farmaceutico`, `fornecedor`, `produto`, `estoque`, `solicitacao`, `notificacao`, `relatorio`). **Proibido** adicionar métodos na `Facade.java` legada (métodos do PR `#1018` já removidos). |
| **Banco de Dados** | `V35`–`V38` já aplicadas (`produto`, `fornecedor`, `farmaceutico`); `V39+` com prefixo `sfar_*` | Isolamento estrutural no schema `public` para as novas tabelas (`sfar_*`), reutilizando `produto(id)` e `fornecedor(id)` existentes + `farmaceutico` como subclasse `JOINED` de `usuario`. |
| **Frontend** | `front/src/sfar/` + `front/pages/sfar/` | Toda lógica, componentes, CSS, tokens, hooks e services da farmácia vivem dentro de `front/src/sfar/`. Todas as rotas ficam sob `/sfar/...` (telas legadas do PR `#1018` migradas e removidas). |

### Únicos Pontos de Contato Permitidos com o Legado HVU
1. **Backend — Camada Anticorrupção (`sfar/shared/integration/`):** adapters encapsulando consultas a `Medico`, `Animal` e provisionamento de usuário no `KeycloakService` (`KeycloakFarmaciaPort`, `MedicoLookupPort`, `AnimalLookupPort`). Nenhum caso de uso da SFAR importa repositórios legados diretamente.
2. **Backend — Herança de `Usuario`:** `Farmaceutico extends Usuario` (com `crf`).
3. **Backend — `GlobalExceptionHandler`:** reutiliza a hierarquia de exceções existente (`BusinessException`, `ResourceNotFoundException`, `ForbiddenOperationException`, `DuplicateAccountException` e `AccessDeniedException`).
4. **Frontend — Navegação, Auth e HTTP:** reutiliza `front/common/http-common-back.js`, redirecionamento pós-login para role `farmaceutico` (`/sfar/farmaceutico`) em `LoginForm`/`Header03` e **um único botão/card de acesso ao módulo Farmácia (SFAR)** na tela inicial redesenhada do médico (`MainScreenMedico`) + 1 item **"Farmácia"** no `SubheaderMedico` apontando para `/sfar/medico` *(totalmente desvinculado de `SECRETARIO`)*.

---

## 3. Arquitetura DDD (Backend e Frontend)

### 3.1 Estrutura de Pastas no Backend (`br.edu.ufape.hvu.sfar`)

Organização **DDD por Agregado / Entidade (`package-by-feature`)** — tudo relacionado a cada entidade/agregado vive dentro da sua própria pasta:

```text
back/src/main/java/br/edu/ufape/hvu/sfar/
├── shared/                              # Kernel compartilhado do módulo SFAR
│   ├── domain/
│   │   ├── ExpedienteSfarPolicy.java    # Regras Art. 4º e Art. 18 (7h30–12h, 13h–16h30, dias úteis)
│   │   ├── PrazoUtilCalculator.java     # Cálculo de +4 dias úteis, +48h úteis, +3 dias úteis, 24h kit
│   │   └── SfarDomainException.java     # Especializações de regras de domínio (estendendo BusinessException)
│   ├── integration/                     # Camada Anticorrupção (ACL) para o core HVU
│   │   ├── MedicoLookupPort.java        # Busca médico por userId/id sem vazar repositório legado
│   │   ├── AnimalLookupPort.java        # Busca animal resumido (nome/espécie/prontuário) para vínculo em solicitação
│   │   └── KeycloakFarmaciaPort.java    # Provisionamento de usuário com role "farmaceutico"
│   ├── validation/
│   │   ├── CnpjValido.java              # Anotação Jakarta de validação de CNPJ
│   │   └── CnpjValidator.java           # Normalização e validação de CNPJ (migrado do PR #1018)
│   ├── storage/
│   │   └── NotaFiscalPdfStorage.java    # Armazenamento e leitura segura de PDF da Nota Fiscal (sem OCR/parser)
│   └── seed/                            # Orquestrador de seeders SFAR (@Profile({"dev","docker"}) + sfar.seed.enabled=true)
│       └── SfarSeedOrchestrator.java
│
├── farmaceutico/                        # Agregado: Farmaceutico (extends Usuario) [IMPLEMENTADO]
│   ├── domain/                          # Entidade Farmaceutico + FarmaceuticoRepository
│   ├── application/                     # FarmaceuticoService + FarmaceuticoMapper + FarmaceuticoBootstrapRunner
│   ├── dto/                             # CriarFarmaceuticoRequest, AtualizarFarmaceuticoRequest,
│   │                                    # CompletarPrimeiroAcessoFarmaceuticoRequest, FarmaceuticoResumoResponse, FarmaceuticoPerfilResponse
│   ├── api/                             # FarmaceuticoController (/api/v1/sfar/farmaceuticos)
│   └── seed/                            # FarmaceuticoSfarSeeder
│
├── medico/                              # Sub-módulo SFAR: Gestão autônoma de médicos solicitantes [IMPLEMENTADO — FASE 5]
│   ├── domain/                          # PerfilSolicitanteSfar (sfar_perfil_solicitante — escopo Somente Farmácia) + Repository
│   ├── application/                     # MedicoSfarService (lista, cadastra médico via ACL/Keycloak, alterna escopo, redefine senha; sem DELETE)
│   ├── dto/                             # CriarMedicoSfarRequest, AlterarEscopoAcessoMedicoRequest, EscopoContaSfarResponse, MedicoSfarResumoResponse
│   └── api/                             # MedicoSfarController (/api/v1/sfar/medicos) e ContaSfarController (/api/v1/sfar/conta)
│
├── configuracao/                        # Sub-módulo SFAR: Parâmetros operacionais, feriados locais e rotinas sob demanda [IMPLEMENTADO — FASE 5]
│   ├── domain/                          # ConfiguracaoSfar (singleton), FeriadoSfar e repositórios
│   ├── application/                     # ConfiguracaoSfarService, ConfiguracaoSfarMapper e RotinasSfarService
│   ├── dto/                             # ConfiguracaoSfarResponse, ExpedienteResumoResponse, AtualizarConfiguracaoSfarRequest, FeriadoSfarResponse, CriarFeriadoSfarRequest, ExecucaoRotinasResponse
│   └── api/                             # ConfiguracaoSfarController (/api/v1/sfar/configuracoes)
│
├── fornecedor/                          # Agregado: Fornecedor [MIGRADO P/ DDD — PR #1018 + V38]
│   ├── domain/                          # Fornecedor (@Table("fornecedor")) + FornecedorRepository
│   ├── application/                     # FornecedorService + FornecedorMapper (manual @Component)
│   ├── dto/                             # CriarFornecedorRequest, AtualizarFornecedorRequest, AlterarStatusFornecedorRequest,
│   │                                    # FornecedorResumoResponse, FornecedorDetalheResponse, FornecedorOptionResponse
│   ├── api/                             # FornecedorController (/api/v1/sfar/fornecedores — somente FARMACEUTICO)
│   └── seed/                            # FornecedorSfarSeeder
│
├── produto/                             # Agregado: Produto [MIGRADO P/ DDD — PR #1018 + V38]
│   ├── domain/                          # Produto (@Table("produto") + controleEspecial/exigeReceituario/limites) + ProdutoRepository
│   ├── application/                     # ProdutoService + ProdutoMapper (manual @Component)
│   ├── dto/                             # CriarProdutoRequest, AtualizarProdutoRequest, AlterarStatusProdutoRequest,
│   │                                    # ProdutoResumoResponse, ProdutoDetalheResponse, ProdutoOptionResponse
│   ├── api/                             # ProdutoController (/api/v1/sfar/produtos — FARMACEUTICO escrita, FARMACEUTICO/MEDICO leitura)
│   └── seed/                            # ProdutoSfarSeeder
│
├── estoque/                             # Bounded sub-context: NotaEntrada, Lote, MovimentacaoEstoque, AcessoFisico
│   ├── domain/                          # NotaEntrada (metadados PDF), Lote (invariantes saldo/validade),
│   │                                    # MovimentacaoEstoque (imutável), AcessoFisico, SituacaoLote,
│   │                                    # TipoMovimentacao, TipoBaixaEspecial e repositórios (PESSIMISTIC_WRITE)
│   ├── application/                     # EstoqueService, NotaEntradaService, AcessoFisicoService,
│   │                                    # EstoqueScheduler e EstoqueMapper (manual @Component)
│   ├── dto/                             # RegistrarNotaEntradaRequest, RegistrarEntradaAvulsaRequest,
│   │                                    # LoteEstoqueResumoResponse, LoteDisponivelOptionResponse,
│   │                                    # NotaEntradaResumoResponse, NotaEntradaDetalheResponse,
│   │                                    # IndicadoresEstoqueResponse, MovimentacaoResumoResponse,
│   │                                    # AjusteInventarioRequest, AlterarSituacaoLoteRequest,
│   │                                    # BaixaEspecialLoteRequest, RegistrarAcessoFisicoRequest, AcessoFisicoResponse
│   ├── api/                             # NotaEntradaController, EstoqueController, AcessoFisicoController
│   └── seed/                            # EstoqueSfarSeeder (notas + lotes + movimentações coerentes)
│
├── solicitacao/                         # Agregado Rico Principal: Solicitacao + kits + devolução + histórico
│   ├── domain/                          # Solicitacao, ItemSolicitacao, DispensacaoItem, ReservaKitItem,
│   │                                    # ModeloKit, ModeloKitItem, DevolucaoItemMedico, ConferenciaDevolucaoItem,
│   │                                    # HistoricoSolicitacao, ProtocoloContador, enums e repositórios
│   ├── application/                     # SolicitacaoService, ModeloKitService, SolicitacaoScheduler e SolicitacaoMapper
│   ├── dto/                             # DTOs dedicados por tela e por ação (ver Seção 4)
│   ├── api/                             # SolicitacaoController (/api/v1/sfar/solicitacoes) e ModeloKitController (/api/v1/sfar/modelos-kit)
│   └── seed/                            # SolicitacaoSfarSeeder (cenários iniciais + modelo de kit)
│
├── notificacao/                         # Agregado: Notificacao (alertas de estoque, validade e solicitações)
│   ├── domain/                          # Notificacao, TipoReferenciaNotificacao, NotificacaoRepository
│   ├── application/                     # NotificacaoService
│   ├── dto/                             # NotificacaoResumoResponse, ContadorNotificacoesResponse
│   ├── api/                             # NotificacaoController (/api/v1/sfar/notificacoes)
│   └── seed/                            # NotificacaoSfarSeeder
│
└── relatorio/                           # Sub-módulo read-only: Relatórios gerenciais e livro de controlados
    ├── application/                     # RelatorioSfarService (queries agregadas read-only, sem novas tabelas)
    ├── dto/                             # RelatorioSolicitacoesResponse, RelatorioMovimentacaoItemResponse,
    │                                    # RelatorioDevolucaoItemResponse, RelatorioControladosResponse
    └── api/                             # RelatorioSfarController (/api/v1/sfar/relatorios)
```

#### Princípios DDD e Integração Obrigatória entre Agregados
- **Entidades ricas:** invariantes como "saldo do lote nunca negativo", "só dispensar lote `DISPONIVEL` e não vencido", "exigir `numeroReceituario` quando `produto.isExigeReceituario()`", "validar transições de `StatusSolicitacao`" vivem em métodos da entidade (`lote.debitar(qtd)`, `solicitacao.dispensar(...)`, `solicitacao.prorrogarRetirada(justificativa)`).
- **Concorrência de estoque:** toda alteração em `Lote` usa `@Lock(LockModeType.PESSIMISTIC_WRITE)` antes de debitar/estornar/reservar.
- **Auditoria transacional obrigatória:** toda alteração de saldo gera `MovimentacaoEstoque` na mesma transação; toda troca de status gera `HistoricoSolicitacao` com `dataHora` (atendendo comentários `#7.1`/`#7.2`).
- **Integração consistente entre agregados (sem agregados isolados):**
  - `fornecedor` + `produto` servem de base referencial para `estoque`, `solicitacao` e `relatorio`.
  - `NotaEntrada` (em `estoque`) cria `Lote` automaticamente com `localizacaoArmazenamento` e `valorUnitarioCompra`, registra `MovimentacaoEstoque(ENTRADA_NOTA)` e atualiza disponibilidade.
  - `Solicitacao` (dispensação / kit / contingência) debita `Lote` via serviço de aplicação de `estoque`, registra `MovimentacaoEstoque` + `HistoricoSolicitacao` e dispara `Notificacao` (`ESTOQUE_BAIXO`, `SOLICITACAO`).
  - `ConferenciaDevolucaoItem` reintegra ao `Lote` (`ENTRADA_DEVOLUCAO`) ou registra descarte/extravio (`SAIDA_DESCARTE`) de forma atômica.
  - `relatorio` consulta apenas projeções read-only dos dados reais gerados pelos agregados (intervalo de datas + múltiplos filtros de solicitações, movimentações e devoluções).

---

### 3.2 Estrutura de Pastas no Frontend (`front/src/sfar/` e `front/pages/sfar/`)

```text
front/
├── pages/sfar/                          # Rotas finas Next.js (Pages Router) — apenas layout + props
│   ├── farmaceutico/
│   │   ├── index.js                     # Dashboard do farmacêutico (KPIs + atalhos)
│   │   ├── equipe/index.js              # Gestão da equipe farmacêutica (SFAR-72 + ativar/inativar + redefinir senha na Fase 5)
│   │   ├── medicos/index.js             # Cadastro e listagem autônoma de médicos solicitantes (Fase 5)
│   │   ├── configuracoes/index.js       # Feriados locais, expediente/prazos editáveis e execução manual de rotinas (Fase 5)
│   │   ├── fornecedores/index.js        # CRUD de fornecedores
│   │   ├── produtos/index.js            # Cadastro/edição de produtos e entrada avulsa
│   │   ├── notas-entrada/index.js       # Listagem de notas fiscais + visualizador de PDF
│   │   ├── notas-entrada/nova.js        # Adicionar Nota Fiscal (+ upload PDF)
│   │   ├── estoque/index.js             # Análise de estoque (4 KPIs + lotes/validade + movimentações + ociosos)
│   │   ├── acessos/index.js             # Controle de acesso físico de terceiros (SFAR-84)
│   │   ├── solicitacoes/index.js        # Fila/histórico de solicitações
│   │   ├── solicitacoes/[id].js         # Detalhe, análise, dispensação por lote, entrega e prorrogação
│   │   ├── kits/[id]/conferencia.js     # Conferência de devolução de kit/materiais
│   │   ├── modelos-kit/index.js         # Gestão de modelos padronizados de kits cirúrgicos
│   │   ├── notificacoes/index.js        # Central de notificações
│   │   └── relatorios/index.js          # Relatórios de solicitações, movimentações, devoluções e controlados (Recharts + PDF/Excel)
│   └── medico/
│       ├── index.js                     # Hub da Farmácia do Médico (atalhos + resumo de pendências/prazos)
│       ├── nova-solicitacao/index.js    # Solicitação geral (+ repetir anterior)
│       ├── novo-kit/index.js            # Solicitação de kit cirúrgico (+ repetir anterior)
│       ├── controlados/index.js         # Requisição de medicamentos controlados
│       ├── contingencia/index.js        # Solicitação em contingência (48h úteis)
│       ├── devolucao/index.js           # Registro de devolução de medicamentos/materiais/kit
│       ├── solicitacoes/index.js        # Histórico de solicitações do médico
│       ├── solicitacoes/[id].js         # Detalhe, timeline com hora, confirmar recebimento/cancelar/regularizar
│       └── notificacoes/index.js        # Central de notificações do médico
│
└── src/sfar/                            # Módulo isolado no frontend
    ├── shared/
    │   ├── styles/
    │   │   └── sfarTokens.css           # Design System SFAR (variáveis CSS, espaçamentos, cores, tipografia)
    │   ├── components/                  # SfarLayout (com AppSidebar + NotificacaoDropdown), SfarUi (PageHeader,
    │   │                                # SfarButton, KpiCard, StatusBadge, FilterBar, DataTable, EmptyState,
    │   │                                # ConfirmModal), PdfViewerModal, SfarIcon (FontAwesome — ZERO emojis)
    │   └── hooks/                       # useSfarAuth
    ├── farmaceutico/                    # components/, services/farmaceuticoService.js, utils/
    ├── fornecedor/                      # components/, services/fornecedorService.js, utils/
    ├── produto/                         # components/, services/produtoService.js, utils/
    ├── estoque/                         # components/, services/estoqueService.js, utils/
    ├── solicitacao/                     # components/ (inclui kits, modelos e conferência), services/solicitacaoService.js, utils/
    ├── notificacao/                     # components/ (NotificacaoDropdown, CentralNotificacoesManager), services/notificacaoService.js
    └── relatorio/                       # components/, services/relatorioService.js, utils/
```

---

## 4. Padrão Rígido de DTOs Mínimos por Tela e Mappers Manuais

### Regras Inegociáveis na SFAR
1. **Zero `ModelMapper`** em todo o pacote `br.edu.ufape.hvu.sfar`.
2. **Zero retorno de Entidade JPA** em controllers.
3. **Zero DTO genérico espelho do Model** — cada tela/endpoint trafega exclusivamente os campos necessários para aquela tela/ação.
4. **Java `record` imutável** para todos os `*Response` (e `*Request` quando aplicável).
5. **`@JsonIgnoreProperties(ignoreUnknown = false)`** + validações Jakarta em PT-BR em todos os `*Request`.
6. **Listagens via projeção JPQL direta (`SELECT new ...`)** (padrão `PacienteFlatResponse`) eliminando N+1.
7. **Mappers manuais `@Component`** por agregado (`FornecedorMapper`, `ProdutoMapper`, `EstoqueMapper`, `SolicitacaoMapper`, `NotificacaoMapper`), no padrão de `FichaMapper`/`AnimalMapper`.

### Taxonomia de DTOs (Exemplos Concretos)

| Tipo de Tela / Caso de Uso | Padrão de Nome | Exemplo de Campos Mínimos |
|---|---|---|
| **Tabela / Listagem** | `*ResumoResponse` | `LoteEstoqueResumoResponse(Long loteId, Long produtoId, String codigo, String nome, String descricao, CategoriaProduto categoria, UnidadeMedida unidadeMedida, int quantidadeAtual, BigDecimal valorUnitarioCompra, BigDecimal valorTotal, LocalDate dataValidade, String fornecedorNome, String numeroLote, String fabricante, String documentoRegistro, SituacaoLote situacao, boolean abaixoDoMinimo)` |
| **Dropdown / Autocomplete** | `*OptionResponse` | `ProdutoOptionResponse(Long id, String codigo, String nome, UnidadeMedida unidadeMedida, boolean controleEspecial, boolean exigeReceituario)` *(sem exposição de saldo ao médico)* |
| **Tela de Detalhe** | `*DetalheResponse` | `SolicitacaoDetalheResponse(Long id, String numeroProtocolo, CategoriaSolicitacao categoria, StatusSolicitacao status, boolean contingencia, String justificativaContingencia, LocalDateTime prazoRegularizacaoContingencia, LocalDateTime dataCriacao, LocalDateTime dataProcedimento, LocalDateTime prazoMontagem, LocalDateTime dataLimiteRetirada, LocalDateTime dataLimiteDevolucaoKit, String medicoNome, String medicoCrmv, AnimalResumoSfarResponse animal, String observacoesMedico, String observacoesFarmaceutico, List<ItemSolicitacaoDetalheResponse> itens, List<HistoricoSolicitacaoItemResponse> historico)` |
| **Comando de Entrada** | `<Verbo><Entidade>Request` | `DispensarItemRequest(Long itemSolicitacaoId, Long loteId, int quantidadeDispensada, String numeroReceituario)` |

---

## 5. Estratégia de Seeders Profissionais da SFAR + Keycloak Dev

### 5.1 Keycloak (`realm-export-dev.json`)
Para manter paridade com `medico`, `secretario`, `tutor`, `patologista` e `admin_lapa`:
- Adicionar em `roles.realm`: role **`farmaceutico`**.
- Adicionar em `users`: usuário dev **`farmaceutico`** (`email: farmaceutico@farmaceutico.com`, credencial dev no mesmo padrão dos demais, `realmRoles: ["farmaceutico"]`, `id` UUID fixo para casar com o `FarmaceuticoSfarSeeder`).
- Documentar criação equivalente da role `farmaceutico` no realm de produção.

### 5.2 Seeders Profissionais (`sfar/*/seed/`)
Os seeders legados do HVU (`repository/seeders/*`) usam `Faker` aleatório, `count() > 0` cego e não têm guarda de profile. Os novos seeders da SFAR seguirão padrão profissional:
- **Isolamento estrito:**
  ```java
  @Component
  @Profile({"dev", "docker"})
  @ConditionalOnProperty(name = "sfar.seed.enabled", havingValue = "true", matchIfMissing = false)
  ```
  Nunca executam em produção nem em testes (`@ActiveProfiles("test")`).
- **Orquestração determinística (`SfarSeedOrchestrator`):**
  1. `FarmaceuticoSfarSeeder` — cria farmacêutico dev vinculado ao UUID do `realm-export-dev.json` (`CRF-PE 12345`).
  2. `FornecedorSfarSeeder` — 3 fornecedores veterinários realistas verificados por `existsByCnpj`.
  3. `ProdutoSfarSeeder` — 6 produtos curados por `existsByCodigo` (`MED-001` a `MED-004`, `MAT-001`, `INS-001`, incluindo controlados `exigeReceituario=true` e limites de estoque mínimo/máximo).
  4. `EstoqueSfarSeeder` — 2 Notas de Entrada + 6 Lotes determinísticos (normal, vencendo em 20 dias para alerta `LOTE_VENCIMENTO`, abaixo do mínimo para `ESTOQUE_BAIXO`, `VENCIDO`, ocioso e `QUARENTENA`), gerando `MovimentacaoEstoque` coerentes com o saldo real de cada lote.
  5. `SolicitacaoSfarSeeder` — 1 `ModeloKit` básico + 3 protocolos fixos idempotentes (`SFAR-SEED-0001` a `SFAR-SEED-0003`: aberta, em análise e concluída) com `HistoricoSolicitacao`.
  6. `NotificacaoSfarSeeder` — 2 notificações iniciais idempotentes vinculadas às solicitações e lotes criados.
- **Idempotência por chave natural** (CNPJ, código, lote, protocolo): pode ser reexecutado múltiplas vezes sem duplicar registros nem depender de tabela vazia.

---

## 6. Modelagem de Banco e Regra Obrigatória de Migrations (`V35`–`V45` aplicadas; próximas `V46+`)

> **Regra obrigatória:** O Hibernate opera com `ddl-auto: validate`. **A cada criação ou alteração em qualquer `@Entity` / model, uma nova migration Flyway incremental (`V{n+1}__descricao_snake_case.sql`) DEVE ser criada na mesma entrega.** Nunca altere uma migration já aplicada em ambiente compartilhado/produção.

### Migrations SFAR Aplicadas (`V35`–`V46` — Imutáveis)
- **`V35__criar_tabela_produto.sql`:** cria tabela `produto` (`id`, `codigo` UNIQUE, `nome`, `descricao`, `categoria VARCHAR(255)`, `unidade_medida VARCHAR(255)`, `valor_unitario DOUBLE PRECISION CHECK >= 0`, `documento_registro`).
- **`V36__adicionar_ativo_em_produto.sql`:** adiciona `ativo BOOLEAN NOT NULL DEFAULT TRUE` em `produto`.
- **`V37__criar_tabela_fornecedor.sql`:** cria tabela `fornecedor` (`id`, `nome`, `cnpj VARCHAR(14)` UNIQUE, `contato`, `email`, `ativo BOOLEAN NOT NULL DEFAULT TRUE`).
- **`V38__estruturar_modulo_sfar_e_evoluir_catalogo.sql`:** cria tabela `farmaceutico` (`id` PK/FK → `usuario(id)`, `crf VARCHAR(30) NOT NULL UNIQUE`), adiciona em `produto` (`controle_especial`, `exige_receituario`, `estoque_minimo >= 0`, `estoque_maximo >= 0`) e adiciona em `fornecedor` (`nome_fantasia`).
- **`V39__criar_modulo_sfar_estoque.sql`:** cria `sfar_nota_entrada` (incluindo `arquivo_pdf_path`/`arquivo_pdf_nome`, sem OCR), `sfar_lote`, `sfar_movimentacao_estoque`, `sfar_acesso_fisico` e 6 índices compostos.
- **`V40__criar_modulo_sfar_solicitacoes.sql`:** cria `sfar_protocolo_contador`, `sfar_solicitacao`, `sfar_item_solicitacao`, `sfar_dispensacao_item`, `sfar_historico_solicitacao` e 6 índices compostos.
- **`V41__criar_modulo_sfar_especiais_e_devolucoes.sql`:** adiciona colunas de contingência, kits e devolução em `sfar_solicitacao` e cria `sfar_reserva_kit_item`, `sfar_modelo_kit`, `sfar_modelo_kit_item`, `sfar_devolucao_item_medico`, `sfar_conferencia_devolucao_item` e 6 índices compostos.
- **`V42__criar_modulo_sfar_notificacoes.sql`:** cria `sfar_notificacao` e 2 índices compostos (`idx_sfar_notif_dest_lida_data`, `idx_sfar_notif_dedup`).
- **`V43__adicionar_setor_em_sfar_solicitacao.sql`:** adiciona coluna `setor VARCHAR(120)` + índice `idx_sfar_sol_setor` em `sfar_solicitacao` (sem alterar a entidade legada `Medico`).
- **`V44__criar_autonomia_operacional_sfar.sql` *(aplicada — Fase 5)*:** cria tabela singleton `sfar_configuracao` (já populada com os padrões vigentes via `INSERT ... ON CONFLICT DO NOTHING`), cria tabela `sfar_feriado` (feriados locais/estaduais e recessos UFAPE com suporte a recorrência anual) e adiciona `ativo BOOLEAN NOT NULL DEFAULT TRUE` em `farmaceutico` para ativação/inativação sincronizada com o Keycloak.
- **`V45__adicionar_paciente_avulso_em_sfar_solicitacao.sql` *(aplicada)*:** adiciona coluna opcional `paciente_avulso VARCHAR(180)` em `sfar_solicitacao` para registrar identificação livre de paciente/caso (ex.: necropsia, animal sem tutor/prontuário) sem poluir ou duplicar registros de `animal`/`tutor` do HVU.
- **`V46__criar_perfil_solicitante_sfar.sql` *(aplicada)*:** cria tabela isolada `sfar_perfil_solicitante (medico_id PK/FK → medico(id), somente_farmacia BOOLEAN NOT NULL DEFAULT FALSE, atualizado_em TIMESTAMP)` para controle de escopo **HVU Completo + Farmácia × Somente Farmácia** sem criar nova role no Keycloak e sem alterar `Medico.java`.
- **Evoluções futuras:** qualquer ajuste posterior em colunas/índices/constraints das entidades gera `V47__...`, sempre sincronizado com os models.

---

## 7. Design System SFAR (Evolução do HVU — Zero Emojis, 100% Ícones)

> Baseado na identidade visual institucional do GestãoHVU (`#327053`, `#EEF8F3`, fonte `Poppins`), mas evoluído para uma interface clínica/hospitalar mais limpa, moderna, legível, responsiva e consistente.

### 7.1 Regra Absoluta de Iconografia
- **PROIBIDO usar emojis em qualquer parte do sistema** (textos, títulos, botões, badges, notificações, alertas, empty states, tabelas ou placeholders).
- **100% ícones vetoriais SVG** utilizando **`@fortawesome/react-fontawesome` + `@fortawesome/free-solid-svg-icons`** (já instalado em `front/package.json` — zero dependência nova!), encapsulados em `src/sfar/shared/components/SfarIcon.js` com tamanhos padronizados (`14px` inline/badges, `16px` botões/inputs, `20px` menus/KPIs, `28px–36px` cards principais).

| Contexto / Ação | Ícone FontAwesome 6 (`free-solid-svg-icons`) |
|---|---|
| Módulo Farmácia / Medicamentos | `faPills` / `faPrescriptionBottleMedical` |
| Estoque / Lotes | `faBoxesStacked` / `faWarehouse` |
| Nota Fiscal / Entrada / PDF | `faFileInvoice` / `faFilePdf` / `faArrowDown` |
| Fornecedores | `faTruckField` / `faBuilding` |
| Solicitação Geral | `faClipboardList` |
| Kit Cirúrgico | `faKitMedical` / `faSuitcaseMedical` |
| Medicamentos Controlados (Portaria 344) | `faShieldHalved` / `faFilePrescription` |
| Contingência / Alerta de Prazo | `faTriangleExclamation` / `faBolt` |
| Devolução / Conferência | `faRotateLeft` / `faClipboardCheck` |
| Histórico / Timeline | `faClockRotateLeft` / `faClock` |
| Notificações | `faBell` |
| Relatórios / Exportar | `faChartColumn` / `faFileExport` / `faPrint` |
| Busca / Filtros / Limpar | `faMagnifyingGlass` / `faFilter` / `faXmark` |
| Ações (Adicionar, Editar, Visualizar, Confirmar, Cancelar, Prorrogar) | `faPlus`, `faPenToSquare`, `faEye`, `faCheck`, `faBan`, `faCalendarPlus` |
| Paciente / Médico | `faPaw`, `faUserDoctor` |

### 7.2 Tokens Visuais (`front/src/sfar/shared/styles/sfarTokens.css`)

```css
:root {
  /* Marca HVU (mantém identidade institucional) */
  --sfar-primary: #327053;
  --sfar-primary-hover: #285B43;
  --sfar-primary-active: #1F4734;
  --sfar-primary-soft: #EEF8F3;
  --sfar-primary-border: #BFE0CF;
  --sfar-focus-ring: 0 0 0 3px rgba(50, 112, 83, 0.22);

  /* Superfícies & Neutros (evolução limpa sobre o legado) */
  --sfar-bg-page: #FFFFFF;
  --sfar-bg-surface: #FFFFFF;
  --sfar-bg-subtle: #F0F4F2;
  --sfar-border: #D5DDD9;
  --sfar-border-strong: #B1BCB6;

  /* Tipografia */
  --sfar-font-family: 'Poppins', -apple-system, BlinkMacSystemFont, sans-serif;
  --sfar-text-primary: #1F2924;
  --sfar-text-secondary: #4B5952;
  --sfar-text-muted: #6E7D75;

  /* Semânticas (WCAG AA — badges, alertas, KPIs) */
  --sfar-info-bg: #EBF4FF;       --sfar-info-text: #1D4ED8;      --sfar-info-border: #BFDBFE;
  --sfar-warning-bg: #FEF6E6;    --sfar-warning-text: #B45309;   --sfar-warning-border: #FDE68A;
  --sfar-danger-bg: #FEF2F2;     --sfar-danger-text: #B91C1C;    --sfar-danger-border: #FECACA;
  --sfar-success-bg: #ECFDF3;    --sfar-success-text: #15803D;   --sfar-success-border: #BBF7D0;
  --sfar-purple-bg: #F3EEFF;     --sfar-purple-text: #6D28D9;    --sfar-purple-border: #DDD6FE;
  --sfar-neutral-bg: #F1F5F3;    --sfar-neutral-text: #475569;   --sfar-neutral-border: #CBD5E1;

  /* Espaçamento, Raios e Elevação */
  --sfar-radius-sm: 8px;
  --sfar-radius-md: 12px;
  --sfar-radius-lg: 16px;
  --sfar-radius-pill: 9999px;
  --sfar-shadow-sm: 0 1px 3px rgba(15, 35, 25, 0.06);
  --sfar-shadow-md: 0 6px 18px rgba(15, 35, 25, 0.08);
  --sfar-container-max: 1280px;
}
```

### 7.3 Escala Tipográfica e Componentes Base
- **Tipografia:** `H1` (`24px / 700` — título de página), `H2` (`18px / 600` — seções), `H3` (`15px / 600` — subtítulos/cards), `Body` (`14px / 400`), `Label` (`13px / 500`), `Badge/Meta` (`12px / 600`).
- **Botões (altura mínima `40px`, transição suave `150ms`, estado `:disabled` + loading `isSubmitting`):**
  - **Primário:** fundo `--sfar-primary`, texto branco, ícone à esquerda.
  - **Secundário / Outline:** fundo branco, borda `--sfar-primary`, texto `--sfar-primary`.
  - **Perigo (Cancelar/Descartar):** fundo `--sfar-danger-bg`, borda `--sfar-danger-border`, texto `--sfar-danger-text` (ou sólido `#B91C1C` em confirmação destrutiva no modal).
  - **Ghost:** texto `--sfar-text-secondary`, hover `--sfar-bg-subtle`.
- **Tabelas (`DataTable`):** cabeçalho em `--sfar-bg-subtle`, linhas com hover `--sfar-primary-soft`, ações alinhadas à direita com ícones + tooltips, responsividade com scroll horizontal limpo ou empilhamento em mobile.
- **KPI Cards (`KpiCard`):** borda lateral colorida por semântica (`3px`), ícone em círculo suave, número em destaque (`28px / 700`) e legenda curta (usado em Análise de Estoque, Dashboard Farmacêutico e Relatórios).
- **Formulários de Solicitação (Stepped / Seções Numeradas):** cards brancos com borda `--sfar-border`, cabeçalho numerado com círculo `--sfar-primary` + ícone, validação inline em tempo real e barra fixa/clara de ações no rodapé.
- **Visualizador de PDF da Nota Fiscal (`PdfViewerModal`):** modal responsivo com `<iframe>` / `<object>` carregando o blob autenticado do PDF (com botão "Abrir em nova aba" e "Baixar PDF"), sem sair da tela de Notas de Entrada.
- **Gráficos (Relatórios `441:187`):** usar **`recharts`** (já instalado em `front/package.json`) com a paleta SFAR (`#327053` para Geral, `#B45309` para Contingência).

### 7.4 Melhoria na Tela Inicial do Médico (`MainScreenMedico`) + Hub `/sfar/medico`
Em vez de jogar 6–7 cards da farmácia diretamente na tela inicial do médico (poluindo `MainScreenMedico`), adotamos uma **arquitetura em 2 níveis limpa**:

1. **`MainScreenMedico` (`/mainMedico`) — Tela Inicial Redesenhada:**
   - Cabeçalho de boas-vindas discreto com nome do médico.
   - Grid limpo e equilibrado com **3 cards principais** (ícone vetorial em badge circular `--sfar-primary-soft`, título, descrição de 1 linha e seta sutil no hover):
     1. **Consultar Agendamentos** (`faCalendarCheck`) → `/agendamentosByMedico/${userId}`
     2. **Meus Pacientes** (`faPaw`) → `/pacientesByMedico/${userId}`
     3. **Farmácia (SFAR)** (`faPrescriptionBottleMedical`) → `/sfar/medico` — subtítulo *"Solicitações, kits cirúrgicos, controlados e devoluções"* + indicador discreto de notificações/pendências não lidas quando houver.
   - No `SubHeader` do médico, adicionar apenas 1 item **"Farmácia"** apontando para `/sfar/medico`.

2. **Hub da Farmácia do Médico (`/sfar/medico`) — Painel Dedicado SFAR:**
   - Integrado à `AppSidebar` vertical unificada (sem exibir métricas/quantidades de estoque — visão de catálogo completo e estoque é exclusiva do perfil `farmaceutico`; o médico consome apenas `/api/v1/sfar/produtos/opcoes` para seleção em formulários).
   - Faixa de **avisos contextuais** no topo em linguagem direta ao usuário (**nunca** citar artigos legais como `"Art. X"` nem portarias/normas como `"Portaria 344"` em textos de interface; manter apenas a orientação operacional, ex.: horário de expediente, contingência pendente ou solicitação pronta para retirada — sempre com ícone FontAwesome, sem emojis).
   - Grid organizado de ações rápidas em 2 grupos claros: **Nova Requisição** (Geral, Kit Cirúrgico, Controlados, Contingência) e **Acompanhamento** (Histórico de Solicitações, Registrar Devolução, Central de Notificações).

3. **Dashboard do Farmacêutico (`/sfar/farmaceutico`):**
   - `AppSidebar` lateral retrátil unificada em 100% da altura da tela (menu vertical à esquerda em todo o HVU/SFAR/LAPA com recolher/expandir, logo no topo e perfil/sair no rodapé).
   - 4 KPIs clicáveis no topo (`Solicitações pendentes`, `Kits aguardando montagem/devolução`, `Estoque abaixo do mínimo`, `Lotes vencendo em 60d / vencidos`) + lista rápida das últimas solicitações pendentes + atalhos de ação rápida (`+ Nova Nota Fiscal`, `+ Novo Produto`, `Ver Relatórios`).

---

## 8. Inventário Completo dos Protótipos Figma & Reconciliação (`Figma × UML × Resolução`)

> Extração completa via MCP do Figma do arquivo `Protótipos de Baixa Fidelidade - SFAR` (`fileKey: M07wYTAqdINjrEuQqJGZIt`, `Page 1` `0:1`): **31 telas/modais/popovers** (15 do perfil Médico + 16 do perfil Farmacêutico) e **10 comentários de revisão**.

### 8.1 Comentários de Revisão no Figma (Pedro Araújo)

| # | Node / Escopo | Status no Figma | Comentário | Ação na Implementação |
|---|---|---|---|---|
| **2** | `158:272` (Adicionar ao estoque) | Resolvido | Colocar busca de produtos já existentes | **Manter** autocomplete de produto existente antes de criar novo lote. |
| **3.1 / 3.2** | `209:222` (Consulta) e `158:272` (Adicionar) | Resolvido | Remover "Ateste técnico" e "Processo vinculado" dessas telas | **Confirmado:** esses campos pertencem somente à `NotaEntrada`. |
| **3.3** | `209:199` (Entrada de estoque) | Resolvido | Adicionar "Ateste técnico" e "Processo vinculado" | **Manter** na listagem (`209:199`) e no cadastro (`536:314`) de `NotaEntrada`. |
| **4** | `209:222` (Consulta de estoque) | Resolvido | Adicionar coluna "Fornecedor" | **Manter** coluna `Fornecedor` (via `Lote → NotaEntrada → Fornecedor`). |
| **5** | `158:272` (Adicionar ao estoque) | Resolvido | Adicionar quantidade mínima e máxima de produto | **Manter** `estoqueMinimo` e `estoqueMaximo` no cadastro de `Produto`. |
| **6.1 / 6.2** | Telas de Detalhe (Farmacêutico e Médico) | Resolvido | Adicionar "Observação do servidor" e "Observação do farmacêutico" | **Manter** (padronizando "Observação do servidor" → **"Observações do Médico"**). |
| **7.1 / 7.2** | Telas de Detalhe (Farmacêutico e Médico) | **Aberto** | Adicionar o horário da mudança de status na visualização das solicitações | **Obrigatório:** exibir `dd/MM/yyyy às HH:mm` em cada item de `HistoricoSolicitacao`. |

---

### 8.2 Inventário Completo — Perfil Médico (15 frames)

| Node ID | Tela no Figma | Conteúdo, Campos, Tabelas e Ações Extraídas | Rota / DTOs Previstos |
|---|---|---|---|
| `132:92` | **Frame modelo de medico** | Template base com barra superior e sino de notificações. | Layout shell `/sfar/medico/*` |
| `75:314` | **Tela inicial de médico** | No Figma trazia 9 cards misturados. **Evolução aprovada (Seção 7.4):** `MainScreenMedico` fica limpa com 3 cards (Agendamentos, Pacientes, **Farmácia SFAR**), e `/sfar/medico` concentra os atalhos da farmácia. | `/mainMedico` → `/sfar/medico` (`PainelMedicoResumoResponse`) |
| `75:340` | **Solicitação geral** | **1. Animal:** busca por nome/prontuário + card resumo.<br>**2. Itens:** busca em catálogo → carrinho (`Item`, `QTD`, `Remover`) + `Observações do Médico`.<br>**3. Solicitante:** nome automático, data, CRMV.<br>*(Seção 4 de papel removida na web.)*<br>**Ações:** aviso *"Retirada em até 4 dias úteis"*, `Repetir solicitação anterior`, `Confirmar`, atalho `Solicitação em contingência`. | `/sfar/medico/nova-solicitacao` (`AbrirSolicitacaoGeralRequest`, `ProdutoOptionResponse`) |
| `75:248` | **Formulário de solicitação de kits** | **1. Animal:** busca + card resumo.<br>**2. Agenda do procedimento:** calendário (`Data do procedimento`) + `Horário do procedimento`.<br>**3. Itens do procedimento:** aviso *"Requer solicitação com 24 horas de antecedência"*, busca → `Carrinho do kit` + `Observações do Médico`.<br>**4. Solicitante.**<br>**Ações:** `Solicitação em contingência`, `Repetir solicitação anterior`, `Confirmar Kit`. | `/sfar/medico/novo-kit` (`AbrirKitCirurgicoRequest`) |
| `98:2` | **Requisição de Medicamentos Controlados** | **1. Animal:** busca + card resumo.<br>**2. Medicamentos solicitados:** `Adicionar medicamento` (filtrado por `controleEspecial=true`), tabela (`Medicamento / Apresentação`, `Quantidade solicitada`).<br>**3. Solicitante** + `Observações do Médico`.<br>**Ações:** `Cancelar`, `Solicitação em contingência`, `Enviar`. | `/sfar/medico/controlados` (`AbrirSolicitacaoControladoRequest`) |
| `75:367` | **Formulário de Contingência** | **1. Animal:** busca + card resumo.<br>**2. Identificação:** protocolo automático, data, médico autenticado.<br>**3. Motivos:** `Motivo da contingência*` + `Justificativa detalhada*` + aviso de regularização em **48 horas úteis**.<br>**4. Itens solicitados:** `Adicionar item +` (Produto*, Apresentação/Unidade, Quantidade*).<br>**Ações:** `Cancelar`, `Enviar solicitação`. | `/sfar/medico/contingencia` (`AbrirSolicitacaoContingenciaRequest`) |
| `173:183` | **Formulário de devolução de medicamentos e materiais** | **1. Dados da devolução:** `Data da devolução*`, `Tipo de devolução*`, `Motivo da devolução*`, `Solicitação vinculada*`, `Médico responsável` (auto).<br>**2. Itens devolvidos:** tabela (`Item`, `Apresentação`, `Lote`, `Validade`, `Quantidade`, `Ações`).<br>**3. Observações**.<br>**Ações:** `Cancelar`, `Enviar`. | `/sfar/medico/devolucao` (`RegistrarDevolucaoMedicoRequest`) |
| `169:243` | **Histórico de solicitações (Médico)** | Busca, filtros por categoria (`Todas`, `Geral`, `Kits Cirúrgicos`, `Controlados`, `Contingência`, `Devoluções`), tabela (`Protocolo`, `Data`, `Itens`, `Status`, `Ação/Prazo`) + contador. | `/sfar/medico/solicitacoes` (`SolicitacaoMedicoResumoResponse`) |
| `312:262` | **Detalhe Médico — Aguardando Análise** | Dados (Protocolo, Categoria, Data, Justificativa, badge Status), Animal (quando vinculado), Solicitante, Itens, Histórico com `dd/MM/yyyy às HH:mm`, Observações do médico e do farmacêutico. **Ação:** `Cancelar Solicitação` (abre modal `330:615`). | `/sfar/medico/solicitacoes/[id]` (`SolicitacaoDetalheResponse`) |
| `297:183` | **Detalhe Médico — Confirmar Recebimento** | Status `Disponível para Retirada`, `Quantidade dispensada` preenchida + prazo limite de retirada. **Ação:** `Confirmar Recebimento` *(+ `Regularizar Contingência` quando aplicável)*. | `/sfar/medico/solicitacoes/[id]` (`ConfirmarRecebimentoRequest`) |
| `312:490` | **Detalhe Médico — Concluída** | Timeline completa com horários; atalho `Registrar Devolução` se for Kit Cirúrgico aguardando devolução. | `/sfar/medico/solicitacoes/[id]` |
| `312:718` | **Detalhe Médico — Cancelada** | Timeline registrando autor e motivo do cancelamento. | `/sfar/medico/solicitacoes/[id]` |
| `330:615` | **Modal Cancelamento Médico** | Confirmação + campo `Motivação*` + botão `Cancelar Solicitação`. | Modal (`CancelarSolicitacaoRequest`) |
| `330:900` | **Central Notificações Médico** | Busca, filtros (`Todas`, `Não lidas`, `Lidas`), tabela (`Data/Hora`, `Mensagem`), marcar como lida, contador. | `/sfar/medico/notificacoes` (`NotificacaoResumoResponse`) |
| `330:1049` | **Notificações Médico (Popover)** | Dropdown rápido do sino com últimas notificações e link "Ver todas". | `NotificacaoDropdown` |

---

### 8.3 Inventário Completo — Perfil Farmacêutico (16 frames + 1 barra)

| Node ID | Tela no Figma | Conteúdo, Campos, Tabelas e Ações Extraídas | Rota / DTOs Previstos |
|---|---|---|---|
| `70:76` | **Frame modelo de farmaceutico** | Template base com barra superior do farmacêutico (`330:1017`). | Layout shell `/sfar/farmaceutico/*` |
| `150:183` | **Tela inicial de farmacêutico** | Atalhos para `Solicitações`, `Entrada de estoque`, `Análise de estoque`, `Central de notificações`, `Relatórios` + `Fornecedores` e 4 KPIs de operação (Seção 7.4). | `/sfar/farmaceutico` (`DashboardFarmaceuticoResponse`) |
| `209:199` | **Entrada de estoque (Notas Fiscais)** | Filtros (`Código`, `NF`, `Período`, `Fornecedor`), botão `Adicionar`, tabela (`Cód.`, `Data Entrada`, `Fornecedor`, `Ateste Técnico`, `Processo vinculado`, `NF`, `Emissão NF`, `Valor`, `Ações`: ver detalhe + **visualizar PDF anexado**). | `/sfar/farmaceutico/notas-entrada` (`NotaEntradaResumoResponse`) |
| `536:314` | **Adicionar Nota Fiscal** | **Dados da NF:** `Nº da NF*`, `Série`, `Data de emissão*`, `Data de entrada*`, `Fornecedor*` (+ botão modal `+ Novo Fornecedor`), `Valor total da NF*`, `Ateste técnico*`, `Processo vinculado`, **upload `Arquivo da NF (PDF)`** (apenas para guardar e visualizar depois — sem leitura automática).<br>**Itens da nota (`+ Adicionar item`):** `Produto`, `Lote`, `Validade`, `Quantidade`, `Valor unitário`, `Valor total`, `Remover` + soma total.<br>**Ações:** `Cancelar`, `Salvar`. | `/sfar/farmaceutico/notas-entrada/nova` (`RegistrarNotaEntradaRequest` + multipart PDF) |
| `209:222` | **Consulta / Análise de estoque** | Busca (`Nome ou código`), filtros (`Categoria`, `Situação`, `Estoque baixo`), botão `Adicionar`, **4 KPIs** (`Produtos no total`, `Com validade vencida`, `Vencendo em até 60 dias`, `Abaixo do estoque mínimo`), tabela (`Código`, `Nome`, `Apresentação`, `Categoria`, `Unidade`, `Quantidade`, `Valor unitário`, `Valor total`, `Validade`, `Fornecedor`, `Lote/Fabricante`, `Doc. de registro`, `Situação`). | `/sfar/farmaceutico/estoque` (`LoteEstoqueResumoResponse`, `IndicadoresEstoqueResponse`) |
| `158:272` | **Adicionar ao estoque (Produto / Lote avulso)** | Autocomplete `Buscar produto existente`, campos: `Nome*`, `Código*`, `Categoria*`, `Unidade de medida*`, `Controle especial` (checkbox), `Exige receituário` (checkbox), `Estoque mín.*`, `Estoque máx.*`, `Doc. de registro`, `Descrição` + dados do lote (`Lote*`, `Fabricante*`, `Validade*`, `Quantidade*`, `Valor unitário*`, `Valor total`). **Ações:** `Cancelar`, `Salvar`. | `/sfar/farmaceutico/produtos` (`CriarProdutoRequest`, `RegistrarEntradaAvulsaRequest`) |
| `218:275` | **Histórico de solicitações (Farmacêutico)** | Busca, abas (`Todas`, `Geral`, `Kits Cirúrgicos`, `Controlados`, `Contingência`, `Devoluções`), tabela (`Protocolo`, `Data`, `Médico`, `Status`, `Ação/Prazo`) + contador. | `/sfar/farmaceutico/solicitacoes` (`SolicitacaoFarmaceuticoResumoResponse`) |
| `312:610` | **Detalhe Farmacêutico — Aguardando Análise** | Seções 1–6 (Dados, Animal, Solicitante, Itens com `Quantidade dispensada`, **seletor de Lote FEFO** e **`Nº do Receituário`** obrigatório se controlado, Histórico com hora, Observações do médico e do farmacêutico). **Ações:** `Disponibilizar Retirada`, `Cancelar Solicitação`. | `/sfar/farmaceutico/solicitacoes/[id]` (`DispensarSolicitacaoRequest`) |
| `330:300` | **Detalhe Farmacêutico — Aguardando Retirada** | Mesma estrutura + prazo limite de retirada. **Ações:** `Confirmar entrega ao Médico` (abre modal `530:282`), **`Prorrogar Retirada (+4 dias úteis)`** (Art. 15 §2º), `Cancelar Solicitação`. | `/sfar/farmaceutico/solicitacoes/[id]` (`ConfirmarEntregaRequest`, `ProrrogarRetiradaRequest`) |
| `330:452` | **Detalhe Farmacêutico — Concluída** | Modo leitura + timeline completa com horários. | `/sfar/farmaceutico/solicitacoes/[id]` |
| `330:184` | **Detalhe Farmacêutico — Cancelada** | Modo leitura + timeline com autor e motivo do cancelamento. | `/sfar/farmaceutico/solicitacoes/[id]` |
| `312:914` | **Modal Cancelamento Farmacêutico** | Confirmação + `Motivação*` + `Cancelar Solicitação`. | Modal (`CancelarSolicitacaoRequest`) |
| `530:282` | **Modal Confirmar Entrega Farmacêutico** | Confirmação de entrega ao médico + campo identificação/observação opcional + `Voltar` / `Confirmar Entrega`. | Modal (`ConfirmarEntregaRequest`) |
| `330:701` | **Central Notificações Farmacêutico** | Busca, filtros (`Todas`, `Não lidas`, `Lidas`), tabela (`Data/Hora`, `Mensagem`), contador. | `/sfar/farmaceutico/notificacoes` (`NotificacaoResumoResponse`) |
| `330:1148` | **Notificações Farmacêutico (Popover)** | Dropdown rápido do sino com alertas recentes e contador. | `NotificacaoDropdown` |
| `441:187` | **Relatórios — Solicitações e contingência** | Filtros (`Período`, `Tipo de solicitação`, `Médico`, `Aplicar`, `Limpar`). **4 KPIs** (`Solicitações no período`, `A regularizar em até 48h úteis`, `Contingências suspensas`, `Canceladas por não retirada`). **2 Gráficos (`recharts`)**: `Solicitações por semana (Geral × Contingência)` e `Itens mais solicitados`. **Tabela paginada** + `Exportar PDF`, `Exportar Excel`, `Imprimir`. | `/sfar/farmaceutico/relatorios` (`RelatorioSolicitacoesResponse`) |

---

### 8.4 Glossário Canônico & Mapeamento Oficial de Status (`UML × UI`)

#### Padronização de Termos
| Termo inconsistente no Figma | Termo Canônico (UML + UI + Código) |
|---|---|
| `Servidor` / `Nome do Servidor` / `Todos os servidores` | **Médico** / **Médico Solicitante** / **Todos os médicos** |
| `Observações do servidor` | **Observações do Médico** (`observacoesMedico`) |
| `Atesto técnico` / `Datra Entrada` / `Doc. de resgistro` / `Contigencia` / `Retiada` | **Ateste Técnico**, **Data de Entrada**, **Doc. de Registro**, **Contingência**, **Retirada** |
| `Consulta de estoque` / `Análise de estoque` | **Análise de Estoque** |
| `Nº da solicitação` (`SOL-XXX`) | **Protocolo** (`numeroProtocolo`, formato `SFAR-AAAA-NNNN`) |
| `Quantidade fornecida` | **Quantidade Dispensada** (`quantidadeDispensada`) |

#### Mapeamento de `StatusSolicitacao` (UML) → Badge no Design System SFAR
| Enum Backend (`StatusSolicitacao`) | Rótulo na UI | Token de Cor | Ícone (`SfarIcon`) |
|---|---|---|---|
| `ABERTA` | Aberta (Aguardando Análise) | `--sfar-info-*` | `faClock` |
| `EM_ANALISE` | Em Análise | `--sfar-warning-*` | `faMagnifyingGlass` |
| `DISPONIVEL_PARA_RETIRADA` | Disponível para Retirada | `--sfar-success-*` | `faBoxOpen` |
| `ATENDIDA_PARCIALMENTE` | Atendida Parcialmente | `--sfar-warning-*` | `faCircleHalfStroke` |
| `AGUARDANDO_DEVOLUCAO_KIT` | Aguardando Devolução do Kit | `--sfar-purple-*` | `faRotateLeft` |
| `CONFERENCIA_KIT` | Em Conferência (Kit) | `--sfar-info-*` | `faClipboardCheck` |
| `CONCLUIDA` | Concluída | `--sfar-primary-soft` / `--sfar-primary` | `faCircleCheck` |
| `CANCELADA` | Cancelada | `--sfar-danger-*` | `faBan` |
| `VENCIDA_NAO_RETIRADA` | Vencida (Não Retirada) | `--sfar-neutral-*` | `faCalendarXmark` |

---

### 8.5 Matriz de Inconsistências e Lacunas (`Figma × UML × Resolução`)

| # | Inconsistência / Lacuna | Decisão Consolidada |
|---|---|---|
| **I1** | Uso de `"Servidor"` em 8+ telas e `"Setor"` em Devolução (`173:183`) e Relatórios (`441:187`). | Trocar `"Servidor"` por **`Médico`**. Para `"Setor"` (distinto de `Especialidade`), armazenar `setor VARCHAR(120)` diretamente em **`sfar_solicitacao`** (`V43`), mantendo a entidade legada `Medico` intocada e expondo seletor/filtros em todas as telas e relatórios SFAR. |
| **I2** | Aviso *"Requer solicitação com 24 horas de antecedência"* copiado por engano na `Solicitação geral` (`75:340`). | Manter 24h **somente** em `Kits Cirúrgicos` (Art. 17 §2º); em `Solicitação Geral`, exibir apenas *"Retirada em até 4 dias úteis"* (Art. 15). |
| **I3** | Notificações/Histórico exibiam *"Regularização em até 24 horas"*. | Padronizar para **48 horas úteis** conforme Art. 11, III da Resolução e Relatório `441:187`. |
| **I4** | Seção 4 ("Recebimento e Uso Exclusivo da Farmácia") colada nos formulários de abertura do médico (`75:340`, `75:248`, `98:2`). | **Remover** dos formulários de criação; manter exclusivamente no fluxo de **Detalhe da Solicitação**. |
| **I5** | Ausência de seleção de **`Lote`** e campo **`Nº do Receituário`** (Portaria 344 — Art. 13º) na dispensação (`312:610`). | **Incluir** seletor de `Lote` (FEFO) e `numeroReceituario` obrigatório quando `exigeReceituario = true`. |
| **I6** | Ausência de tela de **Conferência de Devolução do Farmacêutico** (`ConferenciaDevolucaoItem` — Art. 19º). | **Criar** `/sfar/farmaceutico/kits/[id]/conferencia` com `DestinacaoItem` (`BAIXA_USO`, `RETORNO_ESTOQUE`, `DESCARTE_AVARIA`, `DESCARTE_VALIDADE`, `EXTRAVIO_PERDA`), `numeroReceituario` (se controlado), `justificativa` e `regularizadoNoPrazo`. |
| **I7** | Falta botão/modal **"Prorrogar Retirada (+4 dias úteis)"** (Art. 15 §2º) em `330:300`. | **Incluir** botão `Prorrogar (+4 dias)` com modal de justificativa obrigatória. |
| **I8** | Falta tela/modal de **CRUD de Fornecedores**. | **Incluir** `/sfar/farmaceutico/fornecedores` + modal rápido `+ Novo Fornecedor` dentro de `Adicionar Nota Fiscal`. |
| **I9** | Faltam flags `controleEspecial`/`exigeReceituario` em `158:272` e o 4º KPI `Abaixo do estoque mínimo` em `209:222`. | **Incluir** ambos no formulário de Produto e o 4º KPI + filtro em Análise de Estoque. |
| **I10** | Campo `Arquivo da NF` (`536:314`) ausente no UML. | **Decisão fechada:** aceitar upload **somente PDF** (`arquivo_pdf_path` + `arquivo_pdf_nome` em `sfar_nota_entrada`) apenas para **armazenar e visualizar/baixar depois** — sem OCR/extração automática. |
| **I11** | Card do **Animal** existe na criação mas sumiu nas telas de Detalhe. | **Incluir** card resumido do Animal (Nome, Espécie, Prontuário) no Detalhe quando `animalId != null`. |
| **I12** | Botão `Repetir solicitação anterior` em `75:340` e `75:248`. | **Incluir** endpoint `GET /api/v1/sfar/solicitacoes/minhas/ultima?categoria=...` para preencher o carrinho em 1 clique. |
| **I13** | Tela `Relatórios — Solicitações e contingência` (`441:187`) fora do UML original. | **Incorporar** no pacote `sfar/relatorio/` com filtros por intervalo de datas, tipo, médico, status e movimentações/devoluções, projeções read-only + DTOs mínimos + `recharts` + exportação PDF/Excel/Imprimir. |
| **I14** | Typos e placeholders incorretos nos protótipos de baixa fidelidade. | Corrigir integralmente na implementação do frontend. |

---

## 9. Plano de Execução em Fases (Passo a Passo)

### Estado Atual — `[EP01]`–`[EP10]` + Fase 5 (Autonomia Operacional) 100% Concluídos
- **PR `#1017` (`fix/auditoria-hvu`, merge `ca48ea80`):** consolidou a auditoria pré-merge, correções de fichas/prontuário/vagas/layout/assinatura eletrônica e o plano SFAR.
- **PR `#1018` (`feature/catalogo-produto`, merge `421c0186`):** entregou o CRUD inicial de `Produto` e `Fornecedor` com migrations `V35`–`V37`.
- **PRs `#1040`–`#1046` (`[EP01]`–`[EP10]` 100% concluídos e auditados):**
  - Migrations **`V38`–`V42`** aplicadas e validadas sob `ddl-auto: validate`.
  - Arquitetura DDD isolada em `br.edu.ufape.hvu.sfar/{shared,farmaceutico,fornecedor,produto,estoque,solicitacao,notificacao,relatorio}`, zero `ModelMapper`, zero acoplamento na `Facade.java`, desvinculação total de `SECRETARIO`, bootstrap opcional em produção (`SFAR_BOOTSTRAP_FARMACEUTICO_*`) e 6 seeders determinísticos idempotentes (`SfarSeedOrchestrator`).
  - Design System SFAR (`sfarTokens.css`, `SfarIcon`, `SfarLayout`, `AppSidebar`, `SfarUi`, `NotificacaoDropdown`, `PdfViewerModal`) com todas as 23 páginas Next.js sob `front/pages/sfar/` e relatórios `recharts` + PDF/Excel/impressão.
- **PRs `#1047`–`#1049` (Evoluções pós-auditoria na `develop`):**
  - **`V43`** adicionando campo `setor` em `sfar_solicitacao`, abertura de contingência iniciada pelo farmacêutico selecionando o médico solicitante, limpeza visual dos cards do dashboard e **Primeiro Acesso Autenticado pelo Keycloak** (`POST /api/v1/sfar/farmaceuticos/primeiro-acesso` + `PrimeiroAcessoFarmaceuticoCard`) permitindo provisionar o 1º farmacêutico em homologação/produção sem acesso a secrets de deploy.
- **PR `#1050` — Fase 5 (Autonomia Operacional da Farmácia — Concluída):** migration **`V44`** + gestão autônoma de médicos (`/sfar/farmaceutico/medicos`), ativação/inativação de farmacêuticos e redefinição direta de senhas sem depender de SMTP (`Equipe SFAR`, `Médicos` e *"Alterar senha"*), feriados locais/recessos, parâmetros operacionais editáveis na tela e execução manual sob demanda de rotinas (`/sfar/farmaceutico/configuracoes`), validados com **140/140** testes backend (Testcontainers), **36/36** testes frontend e `npm run build`.
- **PR `#1051` — Paciente Avulso nas Solicitações (Concluída):** migration **`V45`** adicionando coluna opcional `paciente_avulso VARCHAR(180)` em `sfar_solicitacao`, permitindo registrar casos sem cadastro no HVU (ex.: necropsia, animal sem tutor/prontuário) em todos os 4 fluxos, com busca unificada (`COALESCE`), repetição de solicitação anterior, exibição em detalhe, etiquetas/termos de kit e relatórios/livro de controlados.
- **PR `#1052` — Edição de Cabeçalho de Nota de Entrada (Concluída):** `PATCH /api/v1/sfar/notas-entrada/{id}` + `EditarNotaEntradaModal` para corrigir metadados fiscais sem quebrar a trilha imutável de estoque.
- **PRs `#1053`–`#1054` — Controle de Escopo Somente Farmácia (`V46`), Médicos Legados e Novo Meu Perfil (Concluídas):** tabela `sfar_perfil_solicitante`, alternância a qualquer momento entre **HVU Completo + Farmácia** e **Somente Farmácia** (inclusive para médicos legados com `deleted IS NULL`), ocultação automática de Agendamentos/Fichas na `AppSidebar`/`LoginForm`/`/sfar/medico`/`/mainMedico`, e modernização completa das telas **Meu Perfil** e **Editar Meu Perfil** para todos os 6 perfis do HVU (**144/144** testes backend + **38/38** testes frontend + `npm run build`).
- **Acabamento Final de Produção (Concluído):** botão universal **Baixar PDF** disponível em **todas** as solicitações (Geral, Controlados, Contingência e Kit Cirúrgico, em qualquer status, tanto na listagem quanto no detalhe), sugestões dinâmicas de categorias/unidades já usadas no catálogo (`ProdutoFormModal`) e rótulo explícito `CRMV ou SIAPE / Matrícula` para solicitantes sem CRMV.

---

### Fase 0 — Preparação [Concluída]
- [x] Conexão MCP do Figma validada.
- [x] `docs/sfar/PLANO_DE_ACAO_SFAR.md` criado com arquitetura DDD, Design System SFAR e reconciliação completa.
- [x] PR `#1017` (`fix/auditoria-hvu`) e PR `#1018` (`feature/catalogo-produto`) mergeados na `develop`.
- [x] Branch dedicada `feat/ep01-estruturacao-sfar` criada a partir da `develop` atualizada.

---

### Fase 1 — Extração do Figma + Reconciliação (`Figma × UML × Resolução`) [Concluída]
- [x] Extração dos 31 frames (15 Médico + 16 Farmacêutico) e 10 comentários do Figma (`M07wYTAqdINjrEuQqJGZIt`).
- [x] Glossário Canônico, mapeamento de `StatusSolicitacao`, Matriz `I1`–`I14` e Design System SFAR documentados neste plano.

---

### Fase 2 — Fundações Técnicas (Backend + Keycloak + Migrations + Design System Base) [EP01 100% Concluído]

> **Épico vinculado:**
> - [x] **`[EP01]`** ([#937](https://github.com/lmtsufape/hvu/issues/937)) — Estruturação do módulo de farmácia *(13 de 13 sub-issues concluídas e validadas no escopo fundacional EP01+EP02; evoluções de seeders, migrations e testes dos Slices 2–6 seguem atreladas aos épicos `[EP03]`–`[EP10]`)*

#### Infraestrutura, Migrations e Kernel Compartilhado
- [x] **Keycloak (`realm-export-dev.json`):** adicionada role `farmaceutico` e usuário dev `farmaceutico` (`farmaceutico@farmaceutico.com`, UUID fixo `a7f3c8e2-4b1d-4e9a-8c2f-9d1e5b3a7f01`) + `FarmaceuticoBootstrapRunner` opcional por env vars para produção.
- [x] **Migration `V38`:** criada `V38__estruturar_modulo_sfar_e_evoluir_catalogo.sql` (`farmaceutico` + evolução `produto`/`fornecedor`), validada sob `ddl-auto: validate` (`V1`–`V38`).
- [x] **Migration `V39` (Slice 2):** criada `V39__criar_modulo_sfar_estoque.sql` (`sfar_nota_entrada`, `sfar_lote`, `sfar_movimentacao_estoque`, `sfar_acesso_fisico` + 6 índices compostos), validada sob `ddl-auto: validate`.
- [x] **Migration `V40` (Slice 3):** criada `V40__criar_modulo_sfar_solicitacoes.sql` (`sfar_protocolo_contador`, `sfar_solicitacao`, `sfar_item_solicitacao`, `sfar_dispensacao_item`, `sfar_historico_solicitacao` + 6 índices compostos), validada sob `ddl-auto: validate`.
- [x] **Migration `V41` (Slices 4–5):** criada `V41__criar_modulo_sfar_especiais_e_devolucoes.sql` (colunas de contingência/kit/devolução em `sfar_solicitacao`, `sfar_reserva_kit_item`, `sfar_modelo_kit`, `sfar_modelo_kit_item`, `sfar_devolucao_item_medico`, `sfar_conferencia_devolucao_item` + 6 índices compostos), validada sob `ddl-auto: validate`.
- [x] **Migration `V42` (Slice 6):** criada `V42__criar_modulo_sfar_notificacoes.sql` (`sfar_notificacao` + 2 índices compostos), validada sob `ddl-auto: validate`.
- [x] **Backend `sfar/shared/` (EP01–EP10):** `SfarDomainException`, `CnpjValido`/`CnpjValidator`, Camada Anticorrupção (`KeycloakFarmaciaPort`, `MedicoLookupPort`, `AnimalLookupPort`), `NotaFiscalPdfStorage` (upload/streaming PDF sem OCR), `SfarSchedulingConfig`, `ExpedienteSfarPolicy`, `PrazoUtilCalculator` e `SfarSeedOrchestrator` (`FarmaceuticoSfarSeeder`, `FornecedorSfarSeeder`, `ProdutoSfarSeeder`, `EstoqueSfarSeeder`, `SolicitacaoSfarSeeder`, `NotificacaoSfarSeeder`).
- [x] **Frontend Base (`front/src/sfar/shared/` + `AppSidebar`):** `sfarTokens.css`, `useSfarAuth`, `SfarIcon` (FontAwesome 6 — **zero emojis**), `SfarLayout`, `AppSidebar` (sidebar vertical full-height retrátil em todos os perfis), `PageHeader`, `SfarButton`, `KpiCard`, `StatusBadge`, `FilterBar`, `DataTable`, `EmptyState`, `ConfirmModal` e `PdfViewerModal`.

#### Issues do Épico `[EP01]`
- [x] **`[SFAR-01]`** ([#947](https://github.com/lmtsufape/hvu/issues/947)) `[backend]` Implementar entidade `Farmaceutico` — `Farmaceutico extends Usuario` (`JOINED`, `crf` único), `FarmaceuticoService`, `FarmaceuticoMapper`, DTOs `record` mínimos, `FarmaceuticoController` (`/api/v1/sfar/farmaceuticos`), `FarmaceuticoBootstrapRunner` e `FarmaceuticoSfarSeeder`.
- [x] **`[SFAR-02]`** ([#948](https://github.com/lmtsufape/hvu/issues/948)) `[fullstack]` Implementar controle de acesso ao módulo de farmácia — restrição estrita a `FARMACEUTICO` e `MEDICO`, migração de `Produto`/`Fornecedor` para `/api/v1/sfar/*`, desvinculação total de `SECRETARIO`, redirecionamento pós-login em `LoginForm`/`Header03` e guarda `SfarLayout`/`useSfarAuth`.
- [x] **`[SFAR-03]`** ([#949](https://github.com/lmtsufape/hvu/issues/949)) `[frontend]` Implementar layout e navegação do perfil médico — `MainScreenMedico` redesenhada com 3 cards (incluindo **Farmácia SFAR** → `/sfar/medico`), Hub `/sfar/medico` e `AppSidebar`.
- [x] **`[SFAR-04]`** ([#950](https://github.com/lmtsufape/hvu/issues/950)) `[frontend]` Implementar layout e navegação do perfil farmacêutico — `SfarLayout`, `AppSidebar` vertical retrátil full-height, Dashboard `/sfar/farmaceutico` e telas refatoradas de Produtos (`/sfar/farmaceutico/produtos`) e Fornecedores (`/sfar/farmaceutico/fornecedores`).
- [x] **`[SFAR-71]`** ([#1020](https://github.com/lmtsufape/hvu/issues/1020)) `[backend]` Implementar bootstrap de produção do farmacêutico e provisionamento Keycloak dev (`FarmaceuticoBootstrapRunner` + `realm-export-dev.json`).
- [x] **`[SFAR-72]`** ([#1021](https://github.com/lmtsufape/hvu/issues/1021)) `[frontend]` Implementar interface de gestão de farmacêuticos — `/sfar/farmaceutico/equipe` (`FarmaceuticosManager`, `FarmaceuticoFormModal`, `farmaceuticoService`, `farmaceuticoUtils` + testes unitários e atalhos na `AppSidebar` e Dashboard).
- [x] **`[SFAR-73]`** ([#1022](https://github.com/lmtsufape/hvu/issues/1022)) `[backend]` Estruturar arquitetura DDD isolada, camada anticorrupção e DTOs mínimos — zero `ModelMapper`, remoção da `Facade.java`, ports ACL e bloqueio de leitura de catálogo completo ao médico.
- [x] **`[SFAR-74]`** ([#1023](https://github.com/lmtsufape/hvu/issues/1023)) `[backend]` Implementar seeders determinísticos e idempotentes do módulo SFAR — `SfarSeedOrchestrator` extensível via interface `SfarSeeder` (`@Order`) com todos os 6 seeders (`Farmaceutico`, `Fornecedor`, `Produto`, `Estoque`, `Solicitacao`, `Notificacao`) + `SfarSeedOrchestratorTest` validando idempotência.
- [x] **`[SFAR-75]`** ([#1024](https://github.com/lmtsufape/hvu/issues/1024)) `[backend]` Implementar migrations Flyway incrementais e índices — `V35`–`V42` imutáveis validadas em `FlywayIntegrationTest` sob `ddl-auto: validate`.
- [x] **`[SFAR-76]`** ([#1025](https://github.com/lmtsufape/hvu/issues/1025)) `[frontend]` Unificar sidebar vertical retrátil e padronização visual de fundo branco (`AppSidebar` em 100% da altura da tela nas telas autenticadas HVU/SFAR/LAPA + fundo `#FFFFFF`).
- [x] **`[SFAR-77]`** ([#1026](https://github.com/lmtsufape/hvu/issues/1026)) `[frontend]` Implementar Design System SFAR e diretrizes de redação da interface (`sfarTokens.css`, `SfarIcon` 100% FontAwesome sem emojis, sem citações de artigos/portarias e sem métricas de estoque ao médico).
- [x] **`[SFAR-78]`** ([#1027](https://github.com/lmtsufape/hvu/issues/1027)) `[backend]` Implementar suíte de testes de autorização, integridade e fluxos integrados — matriz completa de `403` (todos os 6 perfis), validação de payload/campo desconhecido/duplicidade/404 em `FarmaceuticoIntegrationTest`, `ProdutoIntegrationTest`, `FornecedorIntegrationTest` e `FlywayIntegrationTest`.
- [x] **`[SFAR-79]`** ([#1028](https://github.com/lmtsufape/hvu/issues/1028)) `[documentation]` Atualizar documentação técnica e guia operacional do módulo SFAR (`README.md`, `AGENTS.md` e `PLANO_DE_ACAO_SFAR.md`).

---

### Fase 3 — Implementação por Fatias Verticais (Back + Migration se houver ajuste + Testes + Front)

Cada fatia entrega **Backend (DDD + Mapper manual + DTO mínimo + Testes Testcontainers) + Frontend (`front/src/sfar/` + `front/pages/sfar/` usando o Design System SFAR)** antes de avançar. Status consolidado das 6 fatias (`[EP02]`–`[EP10]`, `[SFAR-05]`–`[SFAR-70]` + complementares `[SFAR-80]`–`[SFAR-90]`):

| Fatia | Status | Épicos | Issues | Escopo Funcional | Regras Críticas Validadas |
|---|---|---|---|---|---|
| **Slice 1 — Cadastros Base** | **Concluído (DDD + V38 + UI SFAR)** | `[EP02]` *(sub-issues fechadas)* | `SFAR-05`–`09` | `Fornecedor` (CRUD + `FornecedorFormModal` reutilizável + `/opcoes`) + `Produto` (CRUD, busca, controle especial, receituário, limites mín/máx, `/opcoes`) | Unicidade CNPJ/código, `controleEspecial`/`exigeReceituario`, `estoqueMinimo`/`estoqueMaximo` (`V38`), desativação lógica (`ativo=false`), acesso exclusivo `FARMACEUTICO` (`MEDICO` apenas em `/opcoes`), zero `SECRETARIO`. |
| **Slice 2 — Notas Fiscais (PDF) & Estoque** | **Concluído (`V39` + DDD + UI SFAR)** | `[EP03]`, `[EP04]` | `SFAR-10`–`24`, `80`–`84` | `NotaEntrada` (`209:199`, `536:314`, upload/visualização PDF, cadastro inline de fornecedor, entrada avulsa) + `Lote` + `MovimentacaoEstoque` + `Análise de Estoque` (`209:222`, 4 KPIs) + `Acesso Físico` + jobs agendados | Lock pessimista no lote, saldo nunca negativo, `atesteTecnico`/`processoVinculado`, PDF só armazenamento/visualização (`sfar_nf_pdfs`), toda alteração grava `MovimentacaoEstoque`, ajuste de inventário, itens ociosos/inservíveis e baixas especiais. |
| **Slice 3 — Solicitação Geral & Controlados** | **Concluído (`V40` + `V41` + DDD + UI SFAR)** | `[EP05]`, `[EP06]`, `[EP07]` *(controlados)* | `SFAR-25`–`44`, `49`–`50`, `85`–`86` | Abertura (`75:340`, `98:2`) com `Repetir solicitação anterior`, motor de expediente/prazos úteis, histórico (`169:243`, `218:275`), detalhe/dispensação por lote FEFO (`312:610`–`330:452`), modais, prorrogação (+4 dias úteis), cancelamento automático (`VENCIDA_NAO_RETIRADA`) | `numeroReceituario` obrigatório para controlados, alerta de média histórica (reserva pessoal), estorno ao estoque no cancelamento, timeline com `dd/MM/yyyy às HH:mm`. |
| **Slice 4 — Contingência** | **Concluído (`V41` + DDD + UI SFAR)** | `[EP07]` *(contingência)* | `SFAR-51`–`53` | Abertura em contingência (`75:367`, justificativa obrigatória), atendimento imediato, regularização pelo médico em 48h úteis | Suspensão automática do benefício de contingência para o médico com pendência >48h úteis até regularizar. |
| **Slice 5 — Kits Cirúrgicos & Devoluções** | **Concluído (`V41` + DDD + UI SFAR)** | `[EP07]` *(kits)*, `[EP08]` | `SFAR-45`–`48`, `54`–`60`, `87`–`88` | Solicitação de kit (`75:248`, 24h antecedência + templates básicos), reserva e prazo de montagem, etiqueta/termos eletrônicos, registro de devolução pelo médico (`173:183`) e Conferência de Devolução pelo farmacêutico (`ConferenciaDevolucaoItem`) | Receituário para controlados usados no kit, destinações (`BAIXA_USO`, `RETORNO_ESTOQUE`, `DESCARTE_AVARIA`, `DESCARTE_VALIDADE`, `EXTRAVIO_PERDA`), prazo excepcional 3 dias úteis, suspensão temporária de novos kits em atraso. |
| **Slice 6 — Notificações, Dashboards & Relatórios** | **Concluído (`V42` + DDD + UI SFAR)** | `[EP09]`, `[EP10]` | `SFAR-61`–`70`, `89`–`90` | `Notificacao` (Central + Popover `330:701`, `330:900`, `330:1049`, `330:1148`), Dashboards, `Relatórios` (`441:187` com filtros + `recharts` + exportação PDF/Excel/Imprimir) e livro/extrato de controlados | Leitura/contagem de não lidas, alertas automáticos de estoque baixo/validade, consultas agregadas read-only sem N+1. |

---

#### Slice 1 — Cadastros Base (`Fornecedor` & `Produto`) [Concluído]
- [x] **`[EP02]`** ([#938](https://github.com/lmtsufape/hvu/issues/938)) — Catálogo de produtos e fornecedores *(migrado para arquitetura DDD SFAR e complementado na `V38`)*
  - [x] **`[SFAR-05]`** ([#951](https://github.com/lmtsufape/hvu/issues/951)) `[backend]` Entidade `Produto` migrada para `sfar/produto/` com validações de domínio e `V38`.
  - [x] **`[SFAR-06]`** ([#952](https://github.com/lmtsufape/hvu/issues/952)) `[fullstack]` Cadastro e edição de produtos completos com `controleEspecial`, `exigeReceituario`, `estoqueMinimo`, `estoqueMaximo` (`V38` + `ProdutoFormModal`).
  - [x] **`[SFAR-07]`** ([#953](https://github.com/lmtsufape/hvu/issues/953)) `[fullstack]` Listagem, pesquisa (`/api/v1/sfar/produtos`) e projeção leve `/opcoes` (`ProdutoOptionResponse`).
  - [x] **`[SFAR-08]`** ([#954](https://github.com/lmtsufape/hvu/issues/954)) `[fullstack]` Ativação e inativação lógica (`PATCH /api/v1/sfar/produtos/{id}/ativo` + `ConfirmModal`).
  - [x] **`[SFAR-09]`** ([#955](https://github.com/lmtsufape/hvu/issues/955)) `[backend + frontend]` Entidade e gerenciamento de fornecedores migrados para `sfar/fornecedor/` (`/api/v1/sfar/fornecedores`, `/opcoes`, `nomeFantasia`, `FornecedorFormModal` reutilizável e `/sfar/farmaceutico/fornecedores`).

---

#### Slice 2 — Notas Fiscais (PDF), Lotes & Análise de Estoque [Concluído]
- [x] **`[EP03]`** ([#939](https://github.com/lmtsufape/hvu/issues/939)) — Entrada de estoque *(100% concluído em `V39` + DDD `sfar/estoque/` + UI SFAR)*
  - [x] **`[SFAR-10]`** ([#956](https://github.com/lmtsufape/hvu/issues/956)) `[backend]` Implementar entidade `NotaEntrada` — dados fiscais, fornecedor, datas, valor total, `processoVinculado`, `atesteTecnico` e metadados do PDF anexado (`arquivo_pdf_path`/`arquivo_pdf_nome`, somente armazenamento/visualização).
  - [x] **`[SFAR-11]`** ([#957](https://github.com/lmtsufape/hvu/issues/957)) `[backend]` Implementar entidade `Lote` — produto, fabricante, validade, quantidades (`CHECK >= 0`), valor unitário, `localizacaoArmazenamento` e `SituacaoLote`.
  - [x] **`[SFAR-12]`** ([#958](https://github.com/lmtsufape/hvu/issues/958)) `[fullstack]` Implementar registro de entrada de estoque — transação atômica de nota + lotes + upload de PDF opcional (`536:314`).
  - [x] **`[SFAR-13]`** ([#959](https://github.com/lmtsufape/hvu/issues/959)) `[frontend]` Implementar interface de entrada de estoque — tela `/sfar/farmaceutico/notas-entrada/nova` + entrada avulsa em `/sfar/farmaceutico/estoque`.
  - [x] **`[SFAR-14]`** ([#960](https://github.com/lmtsufape/hvu/issues/960)) `[fullstack]` Implementar consulta de notas de entrada — listagem com filtros (`209:199`), detalhe e visualização/download do PDF (`PdfViewerModal`).
  - [x] **`[SFAR-15]`** ([#961](https://github.com/lmtsufape/hvu/issues/961)) `[fullstack]` Implementar atualização de estoque por entrada de produtos — atualizar saldo com lock pessimista e registrar `MovimentacaoEstoque(ENTRADA_NOTA)` sem duplicidade.
  - [x] **`[SFAR-80]`** ([#1029](https://github.com/lmtsufape/hvu/issues/1029)) `[fullstack]` Implementar armazenamento e visualizador de PDF da nota fiscal — `NotaFiscalPdfStorage` (sem OCR/extração), endpoint autenticado de streaming/download, volume `sfar_nf_pdfs` e `PdfViewerModal`.
  - [x] **`[SFAR-81]`** ([#1030](https://github.com/lmtsufape/hvu/issues/1030)) `[fullstack]` Implementar cadastro rápido de fornecedor na nota fiscal e entrada avulsa sem NF — `FornecedorFormModal` inline na tela de NF + lote avulso com `nota_entrada_id` nulo (`158:272`).
- [x] **`[EP04]`** ([#940](https://github.com/lmtsufape/hvu/issues/940)) — Gestão e análise de estoque *(100% concluído em `V39` + DDD `sfar/estoque/` + UI SFAR)*
  - [x] **`[SFAR-16]`** ([#962](https://github.com/lmtsufape/hvu/issues/962)) `[backend]` Implementar entidade `MovimentacaoEstoque` — trilha imutável com quantidade, data/hora, `TipoMovimentacao`, motivo, observação, usuário e `referenciaId`.
  - [x] **`[SFAR-17]`** ([#963](https://github.com/lmtsufape/hvu/issues/963)) `[backend]` Implementar serviço de movimentação de estoque — centralizar entrada, saída, reserva, devolução, descarte e ajuste sob `PESSIMISTIC_WRITE`.
  - [x] **`[SFAR-18]`** ([#964](https://github.com/lmtsufape/hvu/issues/964)) `[fullstack]` Implementar consulta de estoque — projeção JPQL plana consolidando produtos, lotes e fornecedor sem N+1.
  - [x] **`[SFAR-19]`** ([#965](https://github.com/lmtsufape/hvu/issues/965)) `[frontend]` Implementar tela de análise de estoque — `/sfar/farmaceutico/estoque` (`209:222`) exibindo código, nome, categoria, quantidade, valores, validade, fornecedor, lote/fabricante, doc. registro e situação.
  - [x] **`[SFAR-20]`** ([#966](https://github.com/lmtsufape/hvu/issues/966)) `[fullstack]` Implementar filtros e pesquisa de estoque — busca por nome/código e filtros por categoria, situação e estoque baixo.
  - [x] **`[SFAR-21]`** ([#967](https://github.com/lmtsufape/hvu/issues/967)) `[fullstack]` Implementar indicadores de estoque — 4 KPIs (`Produtos no total`, `Validade vencida`, `Vencendo em até 60 dias`, `Abaixo do estoque mínimo` — I9).
  - [x] **`[SFAR-22]`** ([#968](https://github.com/lmtsufape/hvu/issues/968)) `[fullstack]` Implementar controle de situação dos lotes — transições entre `DISPONIVEL`, `QUARENTENA`, `VENCIDO` e `ESGOTADO`.
  - [x] **`[SFAR-23]`** ([#969](https://github.com/lmtsufape/hvu/issues/969)) `[fullstack]` Implementar identificação de estoque baixo — comparar saldo consolidado disponível com `estoqueMinimo`.
  - [x] **`[SFAR-24]`** ([#970](https://github.com/lmtsufape/hvu/issues/970)) `[fullstack]` Implementar ajuste de inventário — correção manual de saldo com justificativa obrigatória e registro em `MovimentacaoEstoque`.
  - [x] **`[SFAR-82]`** ([#1031](https://github.com/lmtsufape/hvu/issues/1031)) `[backend]` Implementar rotinas agendadas (`@Scheduled`) de vencimento de lotes e gancho para prazos operacionais (`SfarSchedulingConfig` + `EstoqueScheduler`, extensível nos Slices 3–5).
  - [x] **`[SFAR-83]`** ([#1032](https://github.com/lmtsufape/hvu/issues/1032)) `[fullstack]` Implementar controle de itens ociosos ou inservíveis e baixa por doação ou permuta (`/api/v1/sfar/estoque/lotes/ociosos`, `baixa-especial` e aba Ociosos).
  - [x] **`[SFAR-84]`** ([#1033](https://github.com/lmtsufape/hvu/issues/1033)) `[fullstack]` Implementar registro eletrônico de acesso físico de terceiros à farmácia (`sfar_acesso_fisico`, `/api/v1/sfar/acessos-fisicos` e `/sfar/farmaceutico/acessos`).

---

#### Slice 3 — Solicitação Geral, Atendimento & Medicamentos Controlados
- [x] **`[EP05]`** ([#941](https://github.com/lmtsufape/hvu/issues/941)) — Solicitações de materiais *(100% concluído em `V40` + DDD `sfar/solicitacao/` + UI SFAR)*
  - [x] **`[SFAR-25]`** ([#971](https://github.com/lmtsufape/hvu/issues/971)) `[backend]` Implementar entidade `Solicitacao` — protocolo (`SFAR-AAAA-NNNN`), categoria, status, datas, prazos, contingência e observações.
  - [x] **`[SFAR-26]`** ([#972](https://github.com/lmtsufape/hvu/issues/972)) `[backend]` Implementar entidade `ItemSolicitacao` — produto e quantidades solicitada, dispensada, devolvida e descartada.
  - [x] **`[SFAR-27]`** ([#973](https://github.com/lmtsufape/hvu/issues/973)) `[fullstack]` Implementar seleção de animal para solicitação — busca por nome ou prontuário via `AnimalLookupPort` + card resumo no formulário e no detalhe (I11).
  - [x] **`[SFAR-28]`** ([#974](https://github.com/lmtsufape/hvu/issues/974)) `[fullstack]` Implementar seleção de produtos para solicitação — busca no catálogo, carrinho com adicionar, alterar quantidade e remover.
  - [x] **`[SFAR-29]`** ([#975](https://github.com/lmtsufape/hvu/issues/975)) `[fullstack]` Implementar fluxo de criação de solicitação geral — transação com animal, solicitante, itens, observações, protocolo, validação de expediente (Art. 4º) e aviso de retirada em 4 dias úteis (I2).
  - [x] **`[SFAR-30]`** ([#976](https://github.com/lmtsufape/hvu/issues/976)) `[frontend]` Implementar interface de nova solicitação geral — `/sfar/medico/nova-solicitacao` (`75:340`, sem a seção de papel da farmácia — I4).
  - [x] **`[SFAR-31]`** ([#977](https://github.com/lmtsufape/hvu/issues/977)) `[fullstack]` Implementar histórico de solicitações do médico — `/sfar/medico/solicitacoes` (`169:243`) com busca, abas por categoria e status.
  - [x] **`[SFAR-32]`** ([#978](https://github.com/lmtsufape/hvu/issues/978)) `[fullstack]` Implementar visualização detalhada da solicitação — `/sfar/medico/solicitacoes/[id]` e `/sfar/farmaceutico/solicitacoes/[id]` com itens, animal, observações e timeline com `dd/MM/yyyy às HH:mm`.
  - [x] **`[SFAR-33]`** ([#979](https://github.com/lmtsufape/hvu/issues/979)) `[fullstack]` Implementar repetição de solicitação anterior — endpoint `minhas/ultima?categoria=...` reaproveitando itens sem alterar o registro original (I12).
  - [x] **`[SFAR-34]`** ([#980](https://github.com/lmtsufape/hvu/issues/980)) `[fullstack]` Implementar cancelamento de solicitação pelo médico — permitido nos estados autorizados, com modal de motivação obrigatória (`330:615`).
  - [x] **`[SFAR-85]`** ([#1034](https://github.com/lmtsufape/hvu/issues/1034)) `[backend]` Implementar motor de expediente, cálculo de prazos úteis e feriados (`ExpedienteSfarPolicy` + `PrazoUtilCalculator`: 7h30–12h, 13h–16h30, +4 dias úteis, +48h úteis, +3 dias úteis, janela 8h30–15h de kits e autorização excepcional).
- [x] **`[EP06]`** ([#942](https://github.com/lmtsufape/hvu/issues/942)) — Atendimento de solicitações *(100% concluído em `V40` + DDD `sfar/solicitacao/` + UI SFAR)*
  - [x] **`[SFAR-35]`** ([#981](https://github.com/lmtsufape/hvu/issues/981)) `[backend]` Implementar gerenciamento de transições de status — máquina de estados na entidade `Solicitacao`.
  - [x] **`[SFAR-36]`** ([#982](https://github.com/lmtsufape/hvu/issues/982)) `[fullstack]` Implementar histórico de alterações da solicitação — `HistoricoSolicitacao` gravando status anterior, novo, `dataHora`, autor e descrição (comentários `#7.1`/`#7.2`).
  - [x] **`[SFAR-37]`** ([#983](https://github.com/lmtsufape/hvu/issues/983)) `[fullstack]` Implementar listagem de solicitações para o farmacêutico — `/sfar/farmaceutico/solicitacoes` (`218:275`) com pesquisa e filtros por categoria/status.
  - [x] **`[SFAR-38]`** ([#984](https://github.com/lmtsufape/hvu/issues/984)) `[fullstack]` Implementar análise de solicitação pelo farmacêutico — consultar itens, disponibilidade em estoque, alerta de média histórica e `observacoesFarmaceutico`.
  - [x] **`[SFAR-39]`** ([#985](https://github.com/lmtsufape/hvu/issues/985)) `[backend]` Implementar entidade `DispensacaoItem` — vínculo com `ItemSolicitacao`, `Lote`, `Farmaceutico`, quantidade, data e `numeroReceituario`.
  - [x] **`[SFAR-40]`** ([#986](https://github.com/lmtsufape/hvu/issues/986)) `[fullstack]` Implementar dispensação total e parcial de materiais — seleção de lote (FEFO), baixa de estoque sem duplicidade e exigência de `numeroReceituario` para controlados (I5).
  - [x] **`[SFAR-41]`** ([#987](https://github.com/lmtsufape/hvu/issues/987)) `[fullstack]` Implementar liberação de materiais para retirada — transição para `DISPONIVEL_PARA_RETIRADA` com cálculo de `dataLimiteRetirada` (+4 dias úteis).
  - [x] **`[SFAR-42]`** ([#988](https://github.com/lmtsufape/hvu/issues/988)) `[fullstack]` Implementar confirmação de recebimento de materiais — entrega pelo farmacêutico (`530:282`) e confirmação pelo médico (`297:183`), registrando responsável e data/hora.
  - [x] **`[SFAR-43]`** ([#989](https://github.com/lmtsufape/hvu/issues/989)) `[fullstack]` Implementar cancelamento de solicitação pelo farmacêutico — modal de justificativa (`312:914`), alteração de status e estorno ao estoque quando já dispensado/reservado.
  - [x] **`[SFAR-44]`** ([#990](https://github.com/lmtsufape/hvu/issues/990)) `[fullstack]` Implementar controle de prazo de retirada — prorrogação excepcional (+4 dias úteis com justificativa pelo farmacêutico — I7) e cancelamento automático (`VENCIDA_NAO_RETIRADA`) com retorno ao estoque.
  - [x] **`[SFAR-86]`** ([#1035](https://github.com/lmtsufape/hvu/issues/1035)) `[fullstack]` Implementar detecção de formação de reserva pessoal baseada em média histórica — cálculo de consumo médio por médico/especialidade com alerta na análise e justificativa técnica.
- [x] **`[EP07]`** ([#943](https://github.com/lmtsufape/hvu/issues/943)) — Solicitações especiais *(100% concluído em `V41` + DDD + UI SFAR: Controlados, Contingência e Kits Cirúrgicos)*
  - [x] **`[SFAR-49]`** ([#995](https://github.com/lmtsufape/hvu/issues/995)) `[fullstack]` Implementar solicitação de medicamentos controlados — filtro por `controleEspecial = true`, rastreabilidade específica e validação de `numeroReceituario` na dispensação (Art. 13º).
  - [x] **`[SFAR-50]`** ([#996](https://github.com/lmtsufape/hvu/issues/996)) `[frontend]` Implementar interface de solicitação de medicamentos controlados — `/sfar/medico/controlados` (`98:2`).

---

#### Slice 4 — Solicitações em Contingência [Concluído]
- *(Continuação de **`[EP07]`** [#943](https://github.com/lmtsufape/hvu/issues/943) — parte 2/3: Contingência)*
  - [x] **`[SFAR-51]`** ([#997](https://github.com/lmtsufape/hvu/issues/997)) `[fullstack]` Implementar solicitação em contingência — `contingencia = true`, `justificativaContingencia` obrigatória, cálculo de `prazoRegularizacaoContingencia` (**48h úteis** — I3) e atendimento imediato pelo farmacêutico.
  - [x] **`[SFAR-52]`** ([#998](https://github.com/lmtsufape/hvu/issues/998)) `[frontend]` Implementar interface de solicitação em contingência — `/sfar/medico/contingencia` (`75:367`).
  - [x] **`[SFAR-53]`** ([#999](https://github.com/lmtsufape/hvu/issues/999)) `[fullstack]` Implementar regularização de solicitações em contingência — acompanhamento de prazo, bloqueio/suspensão automática do benefício de contingência após 48h úteis em atraso e liberação após regularização (Art. 11º e Art. 24º-II).

---

#### Slice 5 — Kits Cirúrgicos & Devoluções / Conferência [Concluído]
- *(Conclusão de **`[EP07]`** [#943](https://github.com/lmtsufape/hvu/issues/943) — parte 3/3: Kits Cirúrgicos)*
  - [x] **`[SFAR-45]`** ([#991](https://github.com/lmtsufape/hvu/issues/991)) `[fullstack]` Implementar solicitação de kit cirúrgico — itens, animal, `dataProcedimento` (mínimo 24h de antecedência, salvo urgência autorizada pelo farmacêutico — Art. 17º).
  - [x] **`[SFAR-46]`** ([#992](https://github.com/lmtsufape/hvu/issues/992)) `[frontend]` Implementar interface de solicitação de kit cirúrgico — `/sfar/medico/novo-kit` (`75:248`) com calendário/horário, carrinho e repetir anterior.
  - [x] **`[SFAR-47]`** ([#993](https://github.com/lmtsufape/hvu/issues/993)) `[fullstack]` Implementar reserva de estoque para kits cirúrgicos — reservar e liberar materiais via `MovimentacaoEstoque` sem duplicar baixa na dispensação.
  - [x] **`[SFAR-48]`** ([#994](https://github.com/lmtsufape/hvu/issues/994)) `[fullstack]` Implementar controle de prazos dos kits cirúrgicos — prazo de montagem (janela 8h30–15h → 24h), retirada, devolução (até 3 dias úteis excepcionais) e suspensão temporária de novos kits em atraso.
  - [x] **`[SFAR-87]`** ([#1036](https://github.com/lmtsufape/hvu/issues/1036)) `[fullstack]` Implementar modelos padronizados de kits cirúrgicos básicos — cadastro de templates opcionais pela SFAR para seleção rápida pelo médico no formulário de kit.
- [x] **`[EP08]`** ([#944](https://github.com/lmtsufape/hvu/issues/944)) — Devolução de materiais *(100% concluído em `V41` + DDD + UI SFAR)*
  - [x] **`[SFAR-54]`** ([#1000](https://github.com/lmtsufape/hvu/issues/1000)) `[backend]` Implementar entidade `ConferenciaDevolucaoItem` — quantidade, `DestinacaoItem`, justificativa, `reintegradoAoEstoque`, `regularizadoNoPrazo`, data e observações.
  - [x] **`[SFAR-55]`** ([#1001](https://github.com/lmtsufape/hvu/issues/1001)) `[fullstack]` Implementar solicitação de devolução de materiais — registro pelo médico dos materiais a devolver vinculados à solicitação/kit.
  - [x] **`[SFAR-56]`** ([#1002](https://github.com/lmtsufape/hvu/issues/1002)) `[frontend]` Implementar interface de devolução de materiais — `/sfar/medico/devolucao` (`173:183`) exibindo materiais dispensados, lote, validade e quantidades devolvidas.
  - [x] **`[SFAR-57]`** ([#1003](https://github.com/lmtsufape/hvu/issues/1003)) `[fullstack]` Implementar conferência de devolução pelo farmacêutico — tela `/sfar/farmaceutico/kits/[id]/conferencia` (I6) registrando quantidades conferidas, destinação e `numeroReceituario` para controlados usados no kit.
  - [x] **`[SFAR-58]`** ([#1004](https://github.com/lmtsufape/hvu/issues/1004)) `[fullstack]` Implementar reintegração de materiais ao estoque — atualizar saldo do `Lote` (`ENTRADA_DEVOLUCAO`) após aprovação da reintegração.
  - [x] **`[SFAR-59]`** ([#1005](https://github.com/lmtsufape/hvu/issues/1005)) `[fullstack]` Implementar registro de descarte e perda de materiais — destinações `BAIXA_USO`, `DESCARTE_AVARIA`, `DESCARTE_VALIDADE` e `EXTRAVIO_PERDA` com auditoria em `MovimentacaoEstoque`.
  - [x] **`[SFAR-60]`** ([#1006](https://github.com/lmtsufape/hvu/issues/1006)) `[fullstack]` Implementar conclusão da devolução de kits cirúrgicos — finalizar conferência, transicionar kit para `CONCLUIDA` e levantar eventual suspensão do médico.
  - [x] **`[SFAR-88]`** ([#1037](https://github.com/lmtsufape/hvu/issues/1037)) `[fullstack]` Implementar etiqueta de identificação e termos eletrônicos de retirada e devolução de kits — geração/impressão da etiqueta do kit e dos termos de retirada e conferência/devolução.

---

#### Slice 6 — Notificações, Dashboards & Relatórios Gerenciais [Concluído]
- [x] **`[EP09]`** ([#945](https://github.com/lmtsufape/hvu/issues/945)) — Central de notificações *(100% concluído em `V42` + DDD + UI SFAR)*
  - [x] **`[SFAR-61]`** ([#1007](https://github.com/lmtsufape/hvu/issues/1007)) `[backend]` Implementar entidade `Notificacao` — título, mensagem, data, `lida`, `TipoReferenciaNotificacao`, `referenciaId` e destinatário.
  - [x] **`[SFAR-62]`** ([#1008](https://github.com/lmtsufape/hvu/issues/1008)) `[backend]` Implementar serviço de geração de notificações — centralizar criação vinculada às operações de estoque e solicitações.
  - [x] **`[SFAR-63]`** ([#1009](https://github.com/lmtsufape/hvu/issues/1009)) `[fullstack]` Implementar notificações relacionadas às solicitações — alertar médico e farmacêutico sobre abertura, disponibilização, prazos, contingência, devolução e cancelamento.
  - [x] **`[SFAR-64]`** ([#1010](https://github.com/lmtsufape/hvu/issues/1010)) `[fullstack]` Implementar notificações de vencimento de lotes — alertar farmacêutico sobre lotes vencendo (≤ 60 dias) e vencidos (`LOTE_VENCIMENTO`).
  - [x] **`[SFAR-65]`** ([#1011](https://github.com/lmtsufape/hvu/issues/1011)) `[fullstack]` Implementar notificações de estoque baixo — alertar farmacêutico quando saldo atingir `estoqueMinimo` (`ESTOQUE_BAIXO`).
  - [x] **`[SFAR-66]`** ([#1012](https://github.com/lmtsufape/hvu/issues/1012)) `[fullstack]` Implementar central de notificações — `/sfar/medico/notificacoes` (`330:900`) e `/sfar/farmaceutico/notificacoes` (`330:701`) com busca, filtros (`Todas`, `Não lidas`, `Lidas`) e marcar como lida.
  - [x] **`[SFAR-67]`** ([#1013](https://github.com/lmtsufape/hvu/issues/1013)) `[frontend]` Implementar indicador de notificações no cabeçalho — sino com contador de não lidas e `NotificacaoDropdown` (`330:1049`, `330:1148`).
- [x] **`[EP10]`** ([#946](https://github.com/lmtsufape/hvu/issues/946)) — Relatórios gerenciais *(100% concluído em DDD read-only + Recharts + PDF/Excel + Livro de Controlados)*
  - [x] **`[SFAR-68]`** ([#1014](https://github.com/lmtsufape/hvu/issues/1014)) `[backend]` Implementar consultas de indicadores gerenciais — `RelatorioSfarService` read-only consolidando estoque, movimentações, solicitações, contingências e devoluções sem N+1.
  - [x] **`[SFAR-69]`** ([#1015](https://github.com/lmtsufape/hvu/issues/1015)) `[frontend]` Implementar dashboard de relatórios da farmácia — `/sfar/farmaceutico/relatorios` (`441:187`) com 4 KPIs, gráficos `recharts`, tabela paginada e exportação PDF/Excel/Imprimir.
  - [x] **`[SFAR-70]`** ([#1016](https://github.com/lmtsufape/hvu/issues/1016)) `[fullstack]` Implementar filtros de relatórios — seleção de intervalo de datas, tipo de solicitação, médico, status e critérios de movimentação/devolução.
  - [x] **`[SFAR-89]`** ([#1038](https://github.com/lmtsufape/hvu/issues/1038)) `[frontend]` Implementar exportação de relatórios em PDF, Excel, impressão e gráficos — `recharts` (Geral × Contingência e itens mais solicitados) + exportação PDF (`jspdf`), Excel/CSV e modo impressão (`441:187`).
  - [x] **`[SFAR-90]`** ([#1039](https://github.com/lmtsufape/hvu/issues/1039)) `[fullstack]` Implementar livro e extrato auditável de medicamentos de controle especial — relatório dedicado consolidando entradas, dispensações com nº de receituário, médico/CRMV, paciente, devoluções e descartes por período.

---

### Fase 4 — Seeders Profissionais, Testes, Documentação e Checklist Pré-Merge [Concluída]
- [x] Implementar `SfarSeedOrchestrator` + os 6 seeders determinísticos/idempotentes (`@Profile({"dev","docker"})` + `sfar.seed.enabled=true`) sincronizados com o `farmaceutico` do `realm-export-dev.json` — gerando dados realistas e coerentes entre todos os agregados.
- [x] **Testes unitários de domínio:** regras de expediente, cálculo de prazos úteis, máquina de estados de `Solicitacao`, invariantes de `Lote` e `ConferenciaDevolucaoItem`.
- [x] **Testes de integração (Testcontainers `postgres:16.0`):**
  - Todas as migrations Flyway (`V1`–`V46`) aplicadas com sucesso (`FlywayIntegrationTest`).
  - Concorrência de dispensação simultânea no mesmo `Lote` (lock pessimista impedindo saldo negativo).
  - Fluxo completo integrado entre agregados DDD (Fornecedor/Produto → Nota Fiscal PDF → Lote/Estoque → Solicitação/Dispensação → Devolução/Conferência → Notificações → Relatórios e Livro de Controlados), garantindo integridade de saldos, movimentações e histórico.
  - Fluxo completo de cada categoria (`GERAL`, `MEDICAMENTOS_CONTROLADOS`, `contingencia`, `KIT_CIRURGICO`), incluindo suspensões, devoluções e estornos.
  - Autorização (`medico` não acessa estoque/dispensação/relatórios; `farmaceutico` não acessa fichas clínicas; `tutor`/`secretario`/`patologista`/`admin_lapa` recebem `403` na SFAR).
- [x] **Documentação Técnica (`README.md`):** atualizar o [README.md](file:///home/luishenrique/workspace/work/lmts/hvu/README.md) na raiz com tudo que foi incluído no módulo SFAR (arquitetura DDD isolada, novos endpoints `/api/v1/sfar/*`, perfil/usuário `farmaceutico` no Keycloak, migrations `V35`–`V46`, seeders `sfar.seed.enabled`, armazenamento de PDF de NF, notificações e relatórios).
- [x] **Validação de build:** `cd back && ./mvnw test` e `cd front && npm run build` com exit code `0`.
- [x] **Auditoria final de qualidade:** zero emojis na UI, zero citações legais na UI, zero vazamento de entidades, zero `ModelMapper` no pacote `sfar`, zero N+1 e 100% de paridade entre models e migrations Flyway.

---

### Fase 5 — Autonomia Operacional da Farmácia (100% pela Interface) [Concluída]

> **Objetivo:** eliminar qualquer dependência cotidiana de acesso ao servidor de produção, variáveis de ambiente (`.env`), terminal, console manual do Keycloak ou atuação do perfil `secretario` para manter a farmácia operando continuamente. Todas as 5 entregas seguem rigorosamente a arquitetura DDD isolada (`br.edu.ufape.hvu.sfar.*`, zero `ModelMapper`, zero alterações na `Facade.java`, DTOs `record` mínimos, Design System SFAR com fundo `#FFFFFF`, zero emojis e zero citações legais/artigos).

#### 5.0 Banco de Dados — Migration `V44__criar_autonomia_operacional_sfar.sql`
- [x] Criar `back/src/main/resources/db/migration/V44__criar_autonomia_operacional_sfar.sql` 100% retrocompatível (`CREATE TABLE IF NOT EXISTS`, `ADD COLUMN IF NOT EXISTS`, `CHECK` constraints e valores padrão seguros sob `ddl-auto: validate`):
  - **Evolução em `farmaceutico`:**
    - `ativo BOOLEAN NOT NULL DEFAULT TRUE` (controle de ativação/inativação lógica sincronizado com `enabled` no Keycloak).
  - **Tabela singleton `sfar_configuracao`:**
    - `id SMALLINT PRIMARY KEY CHECK (id = 1)`
    - `inicio_manha TIME NOT NULL DEFAULT '07:30:00'`
    - `fim_manha TIME NOT NULL DEFAULT '12:00:00'`
    - `inicio_tarde TIME NOT NULL DEFAULT '13:00:00'`
    - `fim_tarde TIME NOT NULL DEFAULT '16:30:00'`
    - `janela_kit_inicio TIME NOT NULL DEFAULT '08:30:00'`
    - `janela_kit_fim TIME NOT NULL DEFAULT '15:00:00'`
    - `dias_uteis_retirada INTEGER NOT NULL DEFAULT 4 CHECK (dias_uteis_retirada BETWEEN 1 AND 30)`
    - `dias_uteis_prorrogacao_retirada INTEGER NOT NULL DEFAULT 4 CHECK (dias_uteis_prorrogacao_retirada BETWEEN 1 AND 30)`
    - `horas_uteis_contingencia INTEGER NOT NULL DEFAULT 48 CHECK (horas_uteis_contingencia BETWEEN 12 AND 240)`
    - `horas_antecedencia_kit INTEGER NOT NULL DEFAULT 24 CHECK (horas_antecedencia_kit BETWEEN 1 AND 168)`
    - `dias_uteis_devolucao_kit INTEGER NOT NULL DEFAULT 3 CHECK (dias_uteis_devolucao_kit BETWEEN 1 AND 30)`
    - `dias_alerta_vencimento INTEGER NOT NULL DEFAULT 60 CHECK (dias_alerta_vencimento BETWEEN 7 AND 365)`
    - `dias_item_ocioso INTEGER NOT NULL DEFAULT 90 CHECK (dias_item_ocioso BETWEEN 15 AND 730)`
    - `atualizado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP`
    - `atualizado_por_id BIGINT REFERENCES farmaceutico(id)`
    - Pré-popular o registro singleton com `INSERT INTO sfar_configuracao (id) VALUES (1) ON CONFLICT (id) DO NOTHING;`.
  - **Tabela `sfar_feriado`:**
    - `id BIGSERIAL PRIMARY KEY`
    - `data DATE NOT NULL`
    - `descricao VARCHAR(160) NOT NULL`
    - `recorrente_anual BOOLEAN NOT NULL DEFAULT FALSE`
    - `criado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP`
    - `criado_por_id BIGINT REFERENCES farmaceutico(id)`
    - `CONSTRAINT uq_sfar_feriado_data UNIQUE (data)` + índice `idx_sfar_feriado_data (data)`.

#### 5.1 Cadastro e Listagem Autônoma de Médicos pela SFAR (`/sfar/farmaceutico/medicos`)
- [x] **Backend (`sfar/medico/` + `KeycloakFarmaciaPort`):**
  - Estender `KeycloakFarmaciaPort` com provisionamento de usuário na role `medico` (`criarUsuarioComRole(username, email, senha, "medico")`), mantendo rollback compensatório caso a persistência no banco falhe.
  - Criar `MedicoSfarService` e `MedicoSfarController` (`/api/v1/sfar/medicos`), **exclusivos `@PreAuthorize("hasRole('FARMACEUTICO')")`**:
    - `GET /api/v1/sfar/medicos?termo=`: lista todos os médicos ativos do HVU (tanto os criados pelo `secretario` quanto pela SFAR) em DTO plano `MedicoSfarResumoResponse(id, nome, email, cpf, telefone, crmv)` sem N+1.
    - `POST /api/v1/sfar/medicos`: recebe `CriarMedicoSfarRequest(nome, email, cpf, telefone, crmv, senha)` com `@JsonIgnoreProperties(ignoreUnknown = false)` e validações Jakarta em PT-BR; valida duplicidade de CPF, e-mail e CRMV (retornando `409 Conflict` se já existir no sistema); cria conta no Keycloak com role `medico` e persiste `Medico` (sem exigir `especialidade`/`instituicao` e sem alterar a entidade legada `Medico.java`).
    - **Regra de proteção do histórico clínico:** **NÃO** expor `DELETE` para médicos pela SFAR (nem permitir alterar especialidades/instituições clínicas do HVU).
- [x] **Frontend (`front/src/sfar/medico/` + `front/pages/sfar/farmaceutico/medicos/index.js`):**
  - Service `medicoSfarService.js`, utils `medicoSfarUtils.js` (máscaras de CPF/telefone, validação e builders) + testes unitários `medicoSfarUtils.test.js`.
  - Componentes `MedicosSfarManager.js` (`PageHeader`, `KpiCard`, `FilterBar`, `DataTable`, `EmptyState`) e `MedicoSfarFormModal.js` (com `isSubmitting`).
  - Rota `/sfar/farmaceutico/medicos` protegida por `<SfarLayout allowedRoles={["farmaceutico"]} navRole="farmaceutico">`.
  - Adicionar item **Médicos** na `AppSidebar` (somente perfil `farmaceutico`) e card no Dashboard `/sfar/farmaceutico`.

#### 5.2 Gestão de Contas e Redefinição Direta de Senha (`Equipe SFAR`, `Médicos` e *"Alterar minha senha"*)
- [x] **Backend (`KeycloakFarmaciaPort` + `sfar/farmaceutico/` + `sfar/medico/`):**
  - Estender `KeycloakFarmaciaPort` usando a Admin API do Keycloak (sem depender de SMTP/e-mail configurado em produção):
    - `alterarStatusUsuario(String userId, boolean enabled)` — habilita/desabilita o login do usuário no Keycloak.
    - `redefinirSenhaUsuario(String userId, String novaSenha)` — define nova senha (`temporary = false`) diretamente no Keycloak.
    - `validarSenhaAtual(String emailOuUsername, String senhaAtual)` — valida a credencial atual no Keycloak antes de permitir troca da própria senha.
  - Endpoints de gestão administrativa (`@PreAuthorize("hasRole('FARMACEUTICO')")`):
    - `PATCH /api/v1/sfar/farmaceuticos/{id}/ativo` (`AlterarStatusFarmaceuticoRequest(boolean ativo)`): atualiza `ativo` no banco e `enabled` no Keycloak; **bloqueia autoinativação** (`id` do farmacêutico logado) e **impede inativar o último farmacêutico ativo** (`400 BusinessException`).
    - `POST /api/v1/sfar/farmaceuticos/{id}/redefinir-senha` (`RedefinirSenhaRequest(String novaSenha)`): redefine senha de outro farmacêutico (mínimo 8 caracteres).
    - `POST /api/v1/sfar/medicos/{id}/redefinir-senha` (`RedefinirSenhaRequest(String novaSenha)`): redefine senha de um médico solicitante diretamente.
  - Endpoint de autoatendimento (`ContaSfarController`, `@PreAuthorize("hasAnyRole('FARMACEUTICO', 'MEDICO')")`):
    - `POST /api/v1/sfar/conta/alterar-senha` (`AlterarPropriaSenhaRequest(String senhaAtual, String novaSenha)`): valida `senhaAtual` no Keycloak, exige `novaSenha` >= 8 caracteres e diferente da atual, e atualiza a credencial do usuário autenticado (`Jwt.getSubject()`).
- [x] **Frontend:**
  - Atualizar `FarmaceuticosManager.js` (`/sfar/farmaceutico/equipe`): exibir `StatusBadge` (`Ativo`/`Inativo`), botão **Ativar / Inativar** (com `ConfirmModal`, desabilitado na própria linha do usuário logado) e botão **Redefinir senha** abrindo `RedefinirSenhaModal.js` reutilizável.
  - Em `MedicosSfarManager.js` (`/sfar/farmaceutico/medicos`): adicionar ação **Redefinir senha** reutilizando `RedefinirSenhaModal.js`.
  - Criar `AlterarMinhaSenhaModal.js` acessível pela barra/cabeçalho da SFAR ou tela de perfil/configurações para farmacêutico e médico trocarem a própria senha sem depender de SMTP.

#### 5.3 Feriados Locais e Recessos na Interface (`/sfar/farmaceutico/configuracoes`)
- [x] **Backend (`sfar/configuracao/` + `ExpedienteSfarPolicy`):**
  - Criar entidade `FeriadoSfar`, `FeriadoSfarRepository` e endpoints em `ConfiguracaoSfarController` (`/api/v1/sfar/configuracoes/feriados`, `@PreAuthorize("hasRole('FARMACEUTICO')")`):
    - `GET /api/v1/sfar/configuracoes/feriados?ano=`: retorna feriados locais/recessos cadastrados pela farmácia + lista informativa (`somenteLeitura: true`) dos feriados nacionais automáticos do ano consultado.
    - `POST /api/v1/sfar/configuracoes/feriados` (`CriarFeriadoSfarRequest(LocalDate data, String descricao, boolean recorrenteAnual)`): valida unicidade da data e persiste.
    - `DELETE /api/v1/sfar/configuracoes/feriados/{id}`: remove feriado local/recesso cadastrado (nunca permite remover feriados nacionais automáticos).
  - Atualizar `ExpedienteSfarPolicy` para consultar os feriados persistidos em `sfar_feriado` (tratando tanto datas pontuais quanto `recorrenteAnual = true` por `MonthDay`) somados aos feriados nacionais automáticos e ao fallback opcional de propriedade, refletindo imediatamente nos cálculos de dias úteis sem reiniciar a aplicação.
- [x] **Frontend (`front/src/sfar/configuracao/`):**
  - Aba/seção **Feriados e Recessos** dentro de `/sfar/farmaceutico/configuracoes`: formulário rápido para incluir data, descrição e checkbox *"Repete todos os anos"* (ex.: feriado municipal / estadual), tabela listando feriados locais com botão remover (`ConfirmModal`) e seção recolhível/informativa mostrando os feriados nacionais calculados automaticamente no ano.

#### 5.4 Configurações Operacionais Editáveis na Interface (`/sfar/farmaceutico/configuracoes`)
- [x] **Backend (`sfar/configuracao/` + integração de domínio):**
  - Criar entidade `ConfiguracaoSfar` (singleton `id = 1`), `ConfiguracaoSfarRepository`, `ConfiguracaoSfarMapper` e `ConfiguracaoSfarService` (com fallback seguro para defaults em memória caso ainda não haja registro em contexto de teste unitário).
  - Endpoints em `ConfiguracaoSfarController`:
    - `GET /api/v1/sfar/configuracoes` (`@PreAuthorize("hasRole('FARMACEUTICO')")`): retorna todos os parâmetros operacionais vigentes e metadados de última atualização.
    - `GET /api/v1/sfar/configuracoes/expediente` (`@PreAuthorize("hasAnyRole('FARMACEUTICO', 'MEDICO')")`): DTO mínimo somente leitura com horários de expediente e prazos para exibir avisos atualizados nas telas do médico sem hardcode.
    - `PUT /api/v1/sfar/configuracoes` (`@PreAuthorize("hasRole('FARMACEUTICO')")`, `AtualizarConfiguracaoSfarRequest`): valida invariantes (`inicioManha < fimManha < inicioTarde < fimTarde`, `janelaKitInicio < janelaKitFim` dentro do expediente, limites de prazos e alertas dentro das faixas da `V44`) e persiste com `atualizadoPor` e `atualizadoEm`.
    - `POST /api/v1/sfar/configuracoes/restaurar-padroes` (`@PreAuthorize("hasRole('FARMACEUTICO')")`): restaura todos os parâmetros aos valores iniciais padrão.
  - Conectar os serviços de domínio à `ConfiguracaoSfar` ativa:
    - `ExpedienteSfarPolicy`: usa `inicioManha`, `fimManha`, `inicioTarde`, `fimTarde`, `janelaKitInicio`, `janelaKitFim`.
    - `PrazoUtilCalculator`: usa `diasUteisRetirada`, `diasUteisProrrogacaoRetirada`, `horasUteisContingencia`, `horasAntecedenciaKit`, `diasUteisDevolucaoKit`.
    - `EstoqueService` / `EstoqueScheduler`: usa `diasAlertaVencimento` (KPI *"Vencendo em até X dias"* e alertas `LOTE_VENCIMENTO`) e `diasItemOcioso` (aba Ociosos).
- [x] **Frontend (`front/src/sfar/configuracao/` + `front/pages/sfar/farmaceutico/configuracoes/index.js`):**
  - Tela `/sfar/farmaceutico/configuracoes` (item **Configurações** na `AppSidebar` e card no Dashboard `/sfar/farmaceutico`) organizada em abas limpas:
    1. **Expediente e Prazos** (horários de funcionamento, janela de kit, prazos de retirada/prorrogação/contingência/antecedência/devolução, dias de alerta de validade e ociosidade + botão *"Restaurar padrões"* com `ConfirmModal`).
    2. **Feriados e Recessos** (Entrega 5.3).
    3. **Alertas e Rotinas** (Entrega 5.5).
  - Atualizar avisos de expediente/prazos nas telas do médico e KPI de validade no estoque para refletirem dinamicamente os valores configurados (com fallback para os padrões atuais).

#### 5.5 Execução Manual de Alertas e Prazos na Interface
- [x] **Backend (`ConfiguracaoSfarController` / `ConfiguracaoSfarService`):**
  - Expor `POST /api/v1/sfar/configuracoes/executar-rotinas` (`@PreAuthorize("hasRole('FARMACEUTICO')")`) executando em ordem os mesmos métodos idempotentes de `EstoqueScheduler` (vencimento de lotes, alertas de validade e estoque baixo) e `SolicitacaoScheduler` (cancelamento de solicitações vencidas não retiradas, notificações de kits em atraso e contingências vencidas).
  - Retornar `ExecucaoRotinasResponse(lotesMarcadosVencidos, alertasValidadeGerados, alertasEstoqueBaixoGerados, solicitacoesExpiradas, kitsAtrasadosNotificados, contingenciasVencidasNotificadas, executadoEm)` para transparência imediata ao farmacêutico.
- [x] **Frontend:**
  - Card **Atualização Sob Demanda** na aba **Alertas e Rotinas** de `/sfar/farmaceutico/configuracoes` (e atalho discreto no Dashboard `/sfar/farmaceutico`) com botão *"Atualizar vencimentos, alertas e prazos agora"* (`isSubmitting`) exibindo os contadores processados e a data/hora da execução.

#### 5.6 Validação, Testes e Critérios de Aceite da Fase 5
- [x] **Testes unitários (Backend + Frontend):**
  - `ConfiguracaoSfarDomainTest`: validação de faixas de horário, prazos inválidos e feriados pontuais × recorrentes anuais em `ExpedienteSfarPolicy` e `PrazoUtilCalculator`.
  - `medicoSfarUtils.test.js` e `configuracaoUtils.test.js` executados via `node --test`.
- [x] **Testes de integração (Testcontainers `postgres:16.0`):**
  - `FlywayIntegrationTest`: validar `>= 44` migrations aplicadas (`sfar_configuracao`, `sfar_feriado`, `farmaceutico.ativo`) sob `ddl-auto: validate`.
  - `MedicoSfarIntegrationTest`: listagem unificada, criação com rollback compensatório em erro no Keycloak, duplicidade `409`, ausência de `DELETE`, redefinição de senha e matriz `403` para todos os perfis não-farmacêutico.
  - `FarmaceuticoIntegrationTest`: ativação/inativação sincronizada com Keycloak, bloqueio de autoinativação e bloqueio de inativar o último farmacêutico ativo, redefinição direta de senha e troca da própria senha (`POST /api/v1/sfar/conta/alterar-senha`).
  - `ConfiguracaoSfarIntegrationTest`: leitura/edição/restauração de parâmetros refletindo imediatamente no cálculo de prazos e expediente, CRUD de feriados locais + cálculo de dias úteis pulando feriado recém-cadastrado, execução manual idempotente de rotinas e matriz `403`.
- [x] **Qualidade e entrega:**
  - `cd back && sh ./mvnw test`, `node --test` (todos os utilitários SFAR) e `cd front && npm run build` com exit code `0`.
  - Atualizar `README.md` e `AGENTS.md` com os novos endpoints, telas e `V44`, sem nunca incluir `application.yml`/`.env` em commit.

#### 5.7 Flexibilidade de Paciente Avulso (`V45` — PR `#1051`) [Concluída]
- [x] **Migration `V45__adicionar_paciente_avulso_em_sfar_solicitacao.sql`:** coluna opcional `paciente_avulso VARCHAR(180)` em `sfar_solicitacao` (mantendo zero acoplamento com `Ficha`, `Agendamento` e sem poluir/duplicar registros em `animal`/`tutor` do HVU).
- [x] **Backend (`sfar/solicitacao/` + `sfar/relatorio/`):** suporte a `pacienteAvulso` em todos os 4 fluxos (`Geral`, `Controlados`, `Contingência` e `Kit Cirúrgico`), projeção `COALESCE(a.nome, s.pacienteAvulso)` na fila/busca, repetição de solicitação anterior, devoluções e relatórios/livro de controlados.
- [x] **Frontend (`front/src/sfar/solicitacao/`):** campo opcional nos formulários de abertura, exibição em `SolicitacaoDetalheView` e documentos/etiquetas de kit (`kitDocumentosPdf.js`).
- [x] **Testes:** `SolicitacaoIntegrationTest` (`deveRegistrarBuscarERepetirSolicitacaoComPacienteAvulsoSemAnimalCadastrado`), `FlywayIntegrationTest` (`>= 45`) e `solicitacaoUtils.test.js` (**141/141** backend + **36/36** frontend + `npm run build`).

#### 5.8 Controle de Escopo de Acesso de Solicitantes (`V46`) [Concluída]
- [x] **Decisão arquitetural (sem nova role no Keycloak e sem alterar `Medico.java`):** atende a patologistas, residentes, docentes ou outros profissionais que precisam requisitar insumos na SFAR sem visualizar a parte clínica de Agendamentos e Fichas do HVU. Todos mantêm a role `medico` no Keycloak e o farmacêutico controla a flag pela interface.
- [x] **Migration `V46__criar_perfil_solicitante_sfar.sql`:** tabela isolada `sfar_perfil_solicitante (medico_id BIGINT PRIMARY KEY REFERENCES medico(id) ON DELETE CASCADE, somente_farmacia BOOLEAN NOT NULL DEFAULT FALSE, atualizado_em TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP)` — retrocompatível (médicos existentes sem registro assumem `somente_farmacia = false`).
- [x] **Backend (`sfar/medico/`):**
  - Entidade `PerfilSolicitanteSfar` e `PerfilSolicitanteSfarRepository`.
  - `POST /api/v1/sfar/medicos` aceita `somenteFarmacia` opcional; `GET /api/v1/sfar/medicos` retorna `somenteFarmacia` sem N+1.
  - `PATCH /api/v1/sfar/medicos/{id}/escopo-acesso` (`@PreAuthorize("hasRole('FARMACEUTICO')")`): permite alternar a qualquer momento entre **HVU Completo + Farmácia** e **Somente Farmácia (SFAR)**.
  - `GET /api/v1/sfar/conta/escopo` (`@PreAuthorize("hasAnyRole('FARMACEUTICO', 'MEDICO')")`): retorna `EscopoContaSfarResponse(somenteFarmacia)` para a conta autenticada.
- [x] **Frontend:**
  - `MedicoSfarFormModal` (`/sfar/farmaceutico/medicos`): seleção explícita do escopo de acesso no cadastro (**HVU Completo + Farmácia** × **Somente Farmácia**).
  - `MedicosSfarManager`: KPIs por escopo, filtro de acesso, badge na listagem e botão de alternância imediata com `ConfirmModal`.
  - `LoginForm`, `AppSidebar`, `/sfar/medico` e `/mainMedico`: quando `somenteFarmacia = true`, redireciona direto para `/sfar/medico`, oculta o grupo **Clínica HVU** (Agendamentos, Pacientes e Fichas) na sidebar e oculta o botão **"Voltar ao HVU"** no painel da farmácia.
- [x] **Testes:** `MedicoSfarIntegrationTest`, `FlywayIntegrationTest` (`>= 46`) e `medicoSfarUtils.test.js`.

#### 5.9 Acabamento de Produção, PDF Universal de Solicitações e Novo Meu Perfil [Concluída]
- [x] **Listagem completa de médicos legados (`PR #1054`):** `MedicoLookupAdapter.listarEntidadesAtivas()` trata `!Boolean.TRUE.equals(m.getDeleted())` (incluindo registros legados com `deleted IS NULL`) + botão explícito **`Só Farmácia`** / **`Liberar HVU`** em `MedicosSfarManager` permitindo alternar o escopo de acesso a qualquer momento mesmo após o cadastro.
- [x] **Modernização de Meu Perfil e Editar Meu Perfil em todos os 6 perfis do HVU (`PR #1054`):** novo design responsivo com fundo branco `#FFFFFF` integrado à `AppSidebar` vertical em `/meuPerfil/[id]`, `/lapa/meuPerfil/[id]`, `/updateMeuPerfil/[id]` e `/lapa/updateMeuPerfil/[id]`, liberando edição para `farmaceutico`, suporte seguro a endereço opcional, botão **Alterar senha** (para farmacêutico e médico) e correção de classes CSS Modules em `AlterarMinhaSenhaModal` e `RedefinirSenhaModal`.
- [x] **PDF universal para todas as solicitações (`gerarSolicitacaoCompletaPdf`):** qualquer solicitação (**Geral**, **Medicamentos Controlados**, **Contingência** ou **Kit Cirúrgico**) em **qualquer status** pode ser baixada em PDF A4 completo (protocolo, categoria, status, solicitante, setor, paciente/avulso, prazos, justificativas, itens, dispensações/lotes/receituários, devoluções, timeline e assinaturas) tanto na fila/listagem (`SolicitacoesListManager`) quanto na tela de detalhe (`SolicitacaoDetalheView`), para médico e farmacêutico.
- [x] **Autocompletar dinâmico de categorias e unidades de medida:** `ProdutoFormModal` combina as sugestões padrão com todas as categorias e unidades já cadastradas no catálogo (`mergeOpcoesTexto`), mantendo liberdade total para criar novas sem chamar TI e reduzindo duplicidades de digitação.
- [x] **Flexibilidade para solicitantes sem CRMV (estagiários/docentes):** campo **`CRMV / Registro (opcional)`** em `/sfar/farmaceutico/medicos` (`CriarMedicoSfarRequest`, `MedicoSfarService` e `MedicoSfarFormModal`), permitindo cadastrar estagiários ou outros solicitantes sem exigir CRMV ou SIAPE, sem conflito de duplicidade quando em branco.

#### Checklist Único de Virada para Produção (Executar Uma Única Vez no Deploy `main`)
- [ ] **Keycloak de produção (realm `lmts`):** criar a realm role **`farmaceutico`** e a 1ª conta de farmacêutico (e-mail, `Email verified = ON`, senha com `Temporary = OFF`, role `farmaceutico`); o próprio farmacêutico conclui o cadastro inicial pela tela `/primeiro-acesso` ao fazer o primeiro login.
- [ ] **Docker Compose / `.env` de produção:** garantir o volume persistente nomeado `sfar_nf_pdfs` montado em `/var/lib/hvu/sfar/notas-fiscais`, `SFAR_STORAGE_NF_DIR=/var/lib/hvu/sfar/notas-fiscais` e `SFAR_SCHEDULER_ENABLED=true`.
- [ ] **Deploy em produção:** validar homologação com o farmacêutico (Jener) e realizar o merge `develop` → `main` para disparo da pipeline de produção.

#### Pontos Opcionais para Alinhamento com o Farmacêutico (Pós-Reunião)
- [x] **Edição de cabeçalho de Nota de Entrada (`PATCH /api/v1/sfar/notas-entrada/{id}`):** implementada (`AtualizarNotaEntradaRequest`, `NotaEntradaService.atualizarCabecalho`, `EditarNotaEntradaModal` + botões na listagem e detalhe de `/sfar/farmaceutico/notas-entrada`), permitindo corrigir erro de digitação nos metadados da nota fiscal (fornecedor, número, série, datas, valor total, processo vinculado, ateste técnico, observação), mantendo ajustes de quantidade de lote exclusivamente via **Ajuste de Inventário** (trilha imutável em `MovimentacaoEstoque`).
- [ ] **Cadastro reaproveitável de paciente sem tutor (se necessário em internações recorrentes):** avaliar se o campo livre `paciente_avulso` por solicitação atende 100% ou se convém criar uma tabela isolada `sfar_paciente_avulso` (sem tocar em `animal`/`tutor` do HVU) para reutilizar o mesmo paciente sem tutor em múltiplas requisições e agrupá-lo nos relatórios.
