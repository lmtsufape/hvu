# Plano de Ação — Módulo Farmácia Hospitalar (SFAR / GestãoHVU)

> Roteiro completo de especificação, design de alta fidelidade (Figma → `pen.dev`), arquitetura DDD isolada, implementação incremental, seeders profissionais e validação do módulo **SFAR (Seção de Farmácia)** no **GestãoHVU**.

---

## 1. Visão Geral, Fontes de Verdade e Escopo

### Fontes de Verdade
1. **Regras de negócio:** [resolucao-sfar.md](file:///home/luishenrique/workspace/work/lmts/hvu/resolucao-sfar.md) (Resolução do Conselho Hospitalar do HVU/UFAPE).
2. **Modelo de domínio:** [uml-sfar.drawio](file:///home/luishenrique/workspace/work/lmts/hvu/uml-sfar.drawio) (12 entidades novas, 8 enums, integração com `Usuario`, `Medico` e `Animal`).
3. **Protótipos de baixa fidelidade (Figma):** validados pelo farmacêutico do HVU (a serem extraídos via MCP do Figma na Fase 1).
4. **Identidade visual vigente:** estilos reais do `/front` do GestãoHVU (cores, tipografia `Poppins`, espaçamentos, componentes).

### Decisões de Escopo Fechadas
- **Perfis de usuário na SFAR:** **somente `farmaceutico` (novo) e `medico` (já existente)**.
  - **Fora de escopo:** Chefia SFAR, Diretoria do HVU, Técnico e Servidor.
  - Todas as aprovações, análises técnicas, dispensações, prorrogações, liberações excepcionais, conferências de devolução e gestão de estoque previstas na resolução ficam sob o perfil **`farmaceutico`**.
  - Todas as solicitações (geral, controlados, contingência e kit cirúrgico) ficam sob o perfil **`medico`**.
- **Retrocompatibilidade de produção:** PostgreSQL 16 ativo (`ddl-auto: validate`), migrations Flyway incrementais a partir de `V35`, zero alteração destrutiva nas tabelas existentes do HVU.

---

## 2. Estratégia de Isolamento Máximo em Relação ao Código Legado

### Por que NÃO criar `sfar-back/` e `sfar-front/` totalmente separados fora de `back/` e `front/`?
Analisando a infraestrutura atual do repositório:
- **`back/Dockerfile`** constrói a aplicação com contexto dentro de `back/` (`COPY . .` → `mvn clean install`). Código Java fora de `back/` quebraria os Dockerfiles e pipelines de deploy existentes, além de impedir FKs diretas e transações ACID entre `Farmaceutico extends Usuario`, `Solicitacao → Medico` e `Solicitacao → Animal`.
- **`front/`** (Next.js 13.5 Pages Router) compartilha autenticação Keycloak (`Bearer` token), sessão única do `medico` e layout base; um app Next separado exigiria segundo servidor/porta e quebraria a navegação integrada do médico.

### Arquitetura Escolhida: Isolamento Máximo no Topo de Cada Camada ("Modular Monolith")
O módulo SFAR ficará **fisicamente isolado no nível mais alto possível** em 3 frentes, sem misturar código com os diretórios legados do HVU:

| Camada | Localização Isolada | Regra de Fronteira |
|---|---|---|
| **Documentação & Design** | `docs/sfar/` (na raiz do repo) | Centraliza `PLANO_DE_ACAO_SFAR.md`, especificação reconciliada, design tokens, prompts do `pen.dev` e arquivos `.pen`. |
| **Backend** | `back/src/main/java/br/edu/ufape/hvu/sfar/` | Pacote raiz próprio em **DDD**. **Proibido** adicionar qualquer método na `Facade.java` legada (~2300 linhas) ou nos `controller/`, `service/`, `model/` legados. |
| **Banco de Dados** | `V35__...` em diante, tabelas com prefixo `sfar_*` | Isolamento visual e estrutural no schema `public` (exceção: `farmaceutico` como subclasse `JOINED` de `usuario`, seguindo `Medico`, `Tutor`, `Secretario`). |
| **Frontend** | `front/src/sfar/` + `front/pages/sfar/` | Toda lógica, componentes, CSS, hooks e services da farmácia vivem dentro de `front/src/sfar/`. As rotas ficam todas sob `/sfar/...`. |

### Únicos Pontos de Contato Permitidos com o Legado HVU
1. **Backend — Camada Anticorrupção (`sfar/shared/integration/`):** adapters dedicados que encapsulam consultas a `Medico`, `Animal` e operações de criação/role no `KeycloakService`. Nenhum caso de uso da SFAR importa repositórios legados diretamente.
2. **Backend — Herança de `Usuario`:** `Farmaceutico extends Usuario` (com `crf`) para reaproveitar login, JWT e tabela `usuario`.
3. **Backend — `GlobalExceptionHandler`:** reutiliza a hierarquia de exceções existente (`BusinessException`, `ResourceNotFoundException`, `ForbiddenOperationException`, `DuplicateAccountException`).
4. **Frontend — Navegação e HTTP:** reutiliza apenas `front/common/http-common-back.js` (instância Axios com JWT), redirecionamento pós-login para role `farmaceutico` (`/sfar/farmaceutico`) e 1 entrada de menu "Farmácia" no `SubHeader` do médico apontando para `/sfar/medico`.

---

## 3. Arquitetura DDD (Backend e Frontend)

### 3.1 Estrutura de Pastas no Backend (`br.edu.ufape.hvu.sfar`)

Organização **package-by-feature / DDD por Agregado** — tudo que pertence a um agregado/entidade vive dentro da sua própria pasta, dividido em camadas explícitas:

```text
back/src/main/java/br/edu/ufape/hvu/sfar/
├── shared/                              # Kernel compartilhado do módulo SFAR
│   ├── domain/
│   │   ├── ExpedienteSfarPolicy.java    # Regras Art. 4º e Art. 18 (7h30–12h, 13h–16h30, dias úteis)
│   │   ├── PrazoUtilCalculator.java     # Cálculo de +4 dias úteis, +48h úteis, +3 dias úteis, 24h kit
│   │   └── SfarDomainException.java     # Especializações de regras de domínio (estendendo BusinessException)
│   ├── integration/                     # Camada Anticorrupção (ACL) para o core HVU
│   │   ├── MedicoLookupPort.java        # Busca médico por userId/id sem vazar repositório legado
│   │   ├── AnimalLookupPort.java        # Busca animal resumido para vínculo opcional em solicitação
│   │   └── KeycloakFarmaciaPort.java    # Provisionamento de usuário com role "farmaceutico"
│   └── seed/                            # Orquestrador de seeders SFAR (@Profile("dev"))
│       └── SfarSeedOrchestrator.java
│
├── farmaceutico/                        # Agregado: Farmaceutico (extends Usuario)
│   ├── domain/                          # Entidade Farmaceutico + FarmaceuticoRepository
│   ├── application/                     # Casos de uso (Cadastrar, BuscarPerfil, Atualizar) + FarmaceuticoMapper
│   ├── dto/                             # CriarFarmaceuticoRequest, FarmaceuticoResumoResponse, FarmaceuticoPerfilResponse
│   ├── api/                             # FarmaceuticoController (/api/v1/sfar/farmaceuticos)
│   └── seed/                            # FarmaceuticoSfarSeeder
│
├── fornecedor/                          # Agregado: Fornecedor
│   ├── domain/                          # Fornecedor (validações de CNPJ/ativo) + FornecedorRepository
│   ├── application/                     # FornecedorService + FornecedorMapper (manual @Component)
│   ├── dto/                             # CriarFornecedorRequest, AtualizarFornecedorRequest,
│   │                                    # FornecedorResumoResponse, FornecedorDetalheResponse, FornecedorOptionResponse
│   ├── api/                             # FornecedorController (/api/v1/sfar/fornecedores)
│   └── seed/                            # FornecedorSfarSeeder
│
├── produto/                             # Agregado: Produto (catálogo mestre)
│   ├── domain/                          # Produto, CategoriaProduto, UnidadeMedida, ProdutoRepository
│   ├── application/                     # ProdutoService + ProdutoMapper (manual @Component)
│   ├── dto/                             # CriarProdutoRequest, AtualizarProdutoRequest,
│   │                                    # ProdutoResumoEstoqueResponse, ProdutoDetalheResponse, ProdutoOptionResponse
│   ├── api/                             # ProdutoController (/api/v1/sfar/produtos)
│   └── seed/                            # ProdutoSfarSeeder
│
├── estoque/                             # Bounded sub-context: NotaEntrada, Lote, MovimentacaoEstoque
│   ├── domain/                          # NotaEntrada, Lote (invariantes de saldo/validade/bloqueio),
│   │                                    # MovimentacaoEstoque (imutável), SituacaoLote, TipoMovimentacao,
│   │                                    # NotaEntradaRepository, LoteRepository (com PESSIMISTIC_WRITE),
│   │                                    # MovimentacaoEstoqueRepository
│   ├── application/                     # EstoqueService (darEntradaNota, baixarParaDispensacao,
│   │                                    # estornarDevolucao, descartarLote, ajustarInventario,
│   │                                    # atualizarSituacaoLotesVencidos) + EstoqueMapper (manual @Component)
│   ├── dto/                             # RegistrarNotaEntradaRequest, LoteResumoResponse, LoteDisponivelOptionResponse,
│   │                                    # NotaEntradaResumoResponse, NotaEntradaDetalheResponse,
│   │                                    # MovimentacaoResumoResponse, AjusteInventarioRequest, DescarteLoteRequest
│   ├── api/                             # NotaEntradaController, LoteController, MovimentacaoEstoqueController
│   └── seed/                            # EstoqueSfarSeeder (notas + lotes + movimentações coerentes)
│
├── solicitacao/                         # Agregado Rico Principal: Solicitacao + itens + dispensação + devolução + histórico
│   ├── domain/                          # Solicitacao (máquina de estados + invariantes de prazo/suspensão),
│   │                                    # ItemSolicitacao, DispensacaoItem, ConferenciaDevolucaoItem,
│   │                                    # HistoricoSolicitacao, CategoriaSolicitacao, StatusSolicitacao,
│   │                                    # DestinacaoItem, SolicitacaoRepository
│   ├── application/                     # SolicitacaoService (abrirGeral, abrirContingencia, abrirKitCirurgico,
│   │                                    # iniciarAnalise, dispensarItens, prorrogarRetirada, confirmarRetirada,
│   │                                    # regularizarContingencia, montarKit, registrarConferenciaDevolucao,
│   │                                    # cancelar, processarVencidasNaoRetiradas) + SolicitacaoMapper (manual)
│   ├── dto/                             # DTOs dedicados por tela e por ação (ver Seção 4)
│   ├── api/                             # SolicitacaoController (/api/v1/sfar/solicitacoes)
│   └── seed/                            # SolicitacaoSfarSeeder (cenários completos de todos os fluxos)
│
└── notificacao/                         # Agregado: Notificacao (alertas de estoque, validade e solicitações)
    ├── domain/                          # Notificacao, TipoReferenciaNotificacao, NotificacaoRepository
    ├── application/                     # NotificacaoService + NotificacaoMapper (manual @Component)
    ├── dto/                             # NotificacaoResumoResponse, ContadorNaoLidasResponse
    ├── api/                             # NotificacaoController (/api/v1/sfar/notificacoes)
    └── seed/                            # NotificacaoSfarSeeder
```

#### Princípios DDD Aplicados no Código
- **Entidades ricas (não anêmicas):** regras como "não permitir saldo negativo no lote", "só dispensar lote `DISPONIVEL` e dentro da validade", "exigir `numeroReceituario` quando `produto.isExigeReceituario()`", "validar transições válidas de `StatusSolicitacao`" vivem em métodos de domínio da entidade (`lote.debitar(qtd)`, `solicitacao.iniciarAnalise(farmaceutico)`, `solicitacao.prorrogarRetirada(justificativa)`), e não espalhadas em `if/else` nos controllers.
- **Concorrência de estoque:** toda alteração de saldo em `Lote` adquire `@Lock(LockModeType.PESSIMISTIC_WRITE)` no lote antes de debitar/estornar/reservar, impedindo condições de corrida entre duas dispensações simultâneas.
- **Trilha de auditoria inseparável:** nenhum saldo de `Lote` muda sem gerar um registro de `MovimentacaoEstoque` na mesma transação `@Transactional`; nenhuma transição de `StatusSolicitacao` ocorre sem gerar um `HistoricoSolicitacao`.
- **Jobs agendados opcionais / checagens idempotentes:** vencimento automático de solicitações após 4 dias úteis (`VENCIDA_NAO_RETIRADA` com estorno ao estoque), marcação de lotes vencidos (`VENCIDO`), bloqueio automático por contingência >48h úteis e kit não devolvido no prazo.

---

### 3.2 Estrutura de Pastas no Frontend (`front/src/sfar/` e `front/pages/sfar/`)

```text
front/
├── pages/sfar/                          # Rotas finas Next.js (Pages Router) — apenas layout + props
│   ├── farmaceutico/
│   │   ├── index.js                     # Dashboard do farmacêutico (pendências + alertas)
│   │   ├── produtos/index.js
│   │   ├── fornecedores/index.js
│   │   ├── notas-entrada/index.js
│   │   ├── estoque/index.js             # Posição por lote/validade + movimentações
│   │   ├── solicitacoes/index.js        # Fila de solicitações (geral, controlados, contingência)
│   │   ├── solicitacoes/[id].js         # Análise, dispensação e retirada
│   │   ├── kits/index.js                # Fila de kits cirúrgicos
│   │   └── kits/[id]/conferencia.js     # Conferência de devolução do kit
│   └── medico/
│       ├── index.js                     # Painel de solicitações do médico + alertas de prazo
│       ├── nova-solicitacao/index.js    # Solicitação geral / controlado / contingência
│       ├── novo-kit/index.js            # Solicitação de kit cirúrgico
│       └── solicitacoes/[id].js         # Detalhe, acompanhamento e regularização
│
└── src/sfar/                            # Módulo isolado (DDD/Feature-sliced no front)
    ├── shared/
    │   ├── components/                  # SfarLayout, SfarSubHeader, StatusBadge, AlertBanner, ConfirmModal, DataTable
    │   ├── hooks/                       # useSfarAuth (valida medico/farmaceutico), usePagination, useDebounce
    │   ├── utils/                       # formatDateLocal (sem UTC bug), formatCurrency, statusLabels
    │   └── styles/                      # tokens.css (alinhado ao HVU)
    ├── fornecedor/                      # components/, services/fornecedorService.js
    ├── produto/                         # components/, services/produtoService.js
    ├── estoque/                         # components/, services/estoqueService.js
    ├── solicitacao/                     # components/, services/solicitacaoService.js
    ├── kit/                             # components/, services/kitService.js
    └── notificacao/                     # components/, services/notificacaoService.js
```

---

## 4. Padrão Rígido de DTOs Mínimos por Tela e Mappers Manuais

### Regras Inegociáveis na SFAR
1. **Zero `ModelMapper`** em todo o pacote `br.edu.ufape.hvu.sfar`.
2. **Zero retorno de Entidade JPA** em controllers.
3. **Zero DTO genérico espelho do Model** — cada tela/endpoint recebe exatamente os campos que exibe ou altera, nada a mais.
4. **Java `record` imutável** para todos os DTOs de resposta (`*Response`) e, sempre que possível, para requests (`*Request`).
5. **`@JsonIgnoreProperties(ignoreUnknown = false)`** + anotações Jakarta Validation com mensagens em PT-BR em todos os `*Request`.
6. **Listagens usam projeção JPQL direta (`SELECT new ...`)** (mesmo padrão de `PacienteFlatResponse`) para eliminar N+1 e não carregar grafos desnecessários.

### Taxonomia de DTOs (Exemplos Concretos)

| Tipo de Tela / Caso de Uso | Padrão de Nome | Exemplo de Campos Mínimos |
|---|---|---|
| **Tabela / Listagem** | `*ResumoResponse` | `ProdutoResumoEstoqueResponse(Long id, String codigo, String nome, CategoriaProduto categoria, UnidadeMedida unidadeMedida, boolean controleEspecial, int quantidadeTotalDisponivel, int estoqueMinimo, boolean abaixoDoMinimo, boolean ativo)` |
| **Dropdown / Autocomplete** | `*OptionResponse` | `ProdutoOptionResponse(Long id, String codigo, String nome, UnidadeMedida unidadeMedida, boolean exigeReceituario)` |
| **Tela de Detalhe** | `*DetalheResponse` | `SolicitacaoDetalheResponse(Long id, String numeroProtocolo, CategoriaSolicitacao categoria, StatusSolicitacao status, boolean contingencia, String justificativaContingencia, LocalDateTime prazoRegularizacaoContingencia, LocalDateTime dataCriacao, LocalDateTime dataLimiteRetirada, LocalDateTime dataLimiteDevolucaoKit, String medicoNome, String medicoCrmv, Long animalId, String animalNome, List<ItemSolicitacaoDetalheResponse> itens, List<HistoricoSolicitacaoItemResponse> historico)` |
| **Comando de Entrada** | `<Verbo><Entidade>Request` | `DispensarItemRequest(Long itemSolicitacaoId, Long loteId, int quantidadeDispensada, String numeroReceituario)` — só o necessário para a ação de dispensar, sem `status`, `id` da solicitação, etc. |

### Padrão de Mapper Manual (`@Component`)
Mesma filosofia de `FichaMapper` e `AnimalMapper`:
- Classe `@Component` por agregado (`ProdutoMapper`, `FornecedorMapper`, `EstoqueMapper`, `SolicitacaoMapper`, `NotificacaoMapper`).
- Métodos explícitos e tipados (`toEntity(CriarProdutoRequest)`, `applyUpdate(AtualizarProdutoRequest, Produto)`, `toDetalheResponse(Produto, int saldoAtual, List<LoteResumoResponse>)`).
- Nunca copia IDs de entrada, nunca dispara lazy loading inesperado fora da transação.

---

## 5. Estratégia de Seeders Profissionais da SFAR

Os seeders legados do HVU (`repository/seeders/*Seeder.java`) usam `Faker` aleatório, checagem frágil `count() > 0`, datas hardcoded e não têm proteção de `@Profile`. Os seeders do módulo SFAR **não** seguirão esse padrão e **não** mexerão nos seeders legados (a menos que desejado depois).

### Arquitetura dos Seeders SFAR
- **Isolamento de ambiente:**
  ```java
  @Component
  @Profile("dev")
  @ConditionalOnProperty(name = "sfar.seed.enabled", havingValue = "true", matchIfMissing = false)
  ```
  Nunca executam em produção nem contaminam testes de integração (`@ActiveProfiles("test")`).
- **Orquestração explícita (`SfarSeedOrchestrator` implementando `ApplicationRunner` com `@Order`):**
  1. `FarmaceuticoSfarSeeder` (cria farmacêutico dev sincronizado com `realm-export-dev.json`)
  2. `FornecedorSfarSeeder` (3 fornecedores veterinários realistas por CNPJ único)
  3. `ProdutoSfarSeeder` (catálogo curado com códigos fixos: `MED-001` antibiótico comum, `MED-002` analgésico controlado Portaria 344 `exigeReceituario=true`, `MED-003` anestésico controlado com estoque baixo, `MAT-001` seringa/luva, `INS-001` fio de sutura)
  4. `EstoqueSfarSeeder` (Notas de entrada + Lotes determinísticos: lote válido farto, lote vencendo em 15 dias para testar alerta `LOTE_VENCIMENTO`, lote vencido `VENCIDO`, lote com saldo abaixo do mínimo para testar `ESTOQUE_BAIXO` — gerando `MovimentacaoEstoque` coerentes com o saldo de cada lote!)
  5. `SolicitacaoSfarSeeder` (cenários determinísticos por `numeroProtocolo` fixo, cobrindo **todos** os fluxos da resolução):
     - `SFAR-SEED-001`: Solicitação Geral `ABERTA` (pronta para análise do farmacêutico).
     - `SFAR-SEED-002`: Solicitação de Controlado `DISPONIVEL_PARA_RETIRADA` (com `DispensacaoItem` + `numeroReceituario` + `dataLimiteRetirada`).
     - `SFAR-SEED-003`: Solicitação em **Contingência** dentro das 48h úteis (para testar regularização pelo médico).
     - `SFAR-SEED-004`: Kit Cirúrgico `AGUARDANDO_DEVOLUCAO_KIT` (para testar tela de conferência de devolução).
     - `SFAR-SEED-005`: Kit Cirúrgico `CONCLUIDA` (com `ConferenciaDevolucaoItem` mostrando `BAIXA_USO`, `RETORNO_ESTOQUE` e `DESCARTE_AVARIA`).
  6. `NotificacaoSfarSeeder` (notificações coerentes vinculadas aos lotes/solicitações criados).
- **Idempotência por chave natural:** cada seeder verifica `existsByCnpj`, `existsByCodigo`, `existsByNumeroLote`, `existsByNumeroProtocolo` — pode rodar 10 vezes seguidas sem duplicar nem falhar, e sem depender de tabela vazia!
- **Integridade garantida:** os saldos dos lotes são sempre o resultado exato das `MovimentacaoEstoque` gravadas (nunca números aleatórios desconexos).

---

## 6. Modelagem de Banco e Migrations (`V35+`)

Todas as tabelas novas seguem `ddl-auto: validate`, `snake_case`, enums como `VARCHAR` (`@Enumerated(EnumType.STRING)`), chaves estrangeiras explícitas e índices nas colunas de consulta/filtro:

- **`V35__criar_modulo_sfar_base.sql`** (pode ser dividida em `V35` catálogo/estoque e `V36` solicitações/notificações para entregas incrementais):
  - `farmaceutico` (`id` PK/FK → `usuario(id)`, `crf VARCHAR(30) NOT NULL UNIQUE`)
  - `sfar_fornecedor` (`cnpj` UNIQUE, `razao_social`, `nome_fantasia`, `telefone`, `email`, `ativo`)
  - `sfar_produto` (`codigo` UNIQUE, `nome`, `descricao`, `categoria`, `unidade_medida`, `controle_especial`, `exige_receituario`, `estoque_minimo`, `estoque_maximo`, `documento_registro`, `ativo`)
  - `sfar_nota_entrada` (`fornecedor_id` FK, `farmaceutico_id` FK, `numero_nota_fiscal`, `serie`, `data_emissao`, `data_recebimento`, `valor_total NUMERIC(12,2)`, `processo_vinculado`, `ateste_tecnico`, UNIQUE `(fornecedor_id, numero_nota_fiscal, serie)`)
  - `sfar_lote` (`produto_id` FK, `nota_entrada_id` FK, `numero_lote`, `fabricante`, `data_fabricacao`, `data_validade`, `quantidade_inicial`, `quantidade_atual CHECK (quantidade_atual >= 0)`, `valor_unitario_compra NUMERIC(12,2)`, `situacao`)
  - `sfar_movimentacao_estoque` (`lote_id` FK, `produto_id` FK, `usuario_id` FK, `data_hora`, `tipo_movimentacao`, `quantidade CHECK (quantidade > 0)`, `motivo`, `observacao`, `referencia_id`)
  - `sfar_solicitacao` (`numero_protocolo` UNIQUE, `medico_id` FK → `medico(id)`, `farmaceutico_id` FK → `farmaceutico(id)`, `animal_id` FK → `animal(id)` nullable, `categoria`, `status`, `contingencia`, `justificativa_contingencia`, `prazo_regularizacao_contingencia`, `data_criacao`, `data_procedimento`, `prazo_montagem`, `data_limite_retirada`, `data_limite_devolucao_kit`, `observacoes_medico`, `observacoes_farmaceutico`)
  - `sfar_item_solicitacao` (`solicitacao_id` FK, `produto_id` FK, `quantidade_solicitada`, `quantidade_dispensada`, `quantidade_devolvida`, `quantidade_descartada`, `observacao`)
  - `sfar_dispensacao_item` (`item_solicitacao_id` FK, `lote_id` FK, `farmaceutico_id` FK, `quantidade_dispensada`, `data_dispensacao`, `numero_receituario`)
  - `sfar_conferencia_devolucao_item` (`item_solicitacao_id` FK, `lote_id` FK, `farmaceutico_id` FK, `data_registro`, `destinacao`, `quantidade`, `justificativa`, `reintegrado_ao_estoque`, `regularizado_no_prazo`, `observacao`)
  - `sfar_historico_solicitacao` (`solicitacao_id` FK, `usuario_id` FK, `data_hora`, `status_anterior`, `status_novo`, `descricao`)
  - `sfar_notificacao` (`destinatario_id` FK → `usuario(id)`, `data_criacao`, `titulo`, `mensagem`, `lida`, `tipo_referencia`, `referencia_id`)

---

## 7. Plano de Execução em Fases (Passo a Passo)

### Fase 0 — Preparação de Ambiente e Organização Documental
- [ ] Conectar o plugin/MCP do **Figma** no Antigravity.
- [ ] Organizar os artefatos de planejamento dentro de `docs/sfar/` (mantendo `resolucao-sfar.md` e `uml-sfar.drawio` referenciados ou movidos para `docs/sfar/`).
- [ ] Garantir que a branch atual (`fix/auditoria-hvu`) seja finalizada/mergida antes de abrir uma branch dedicada `feat/modulo-sfar` a partir da `develop` atualizada.

---

### Fase 1 — Extração do Figma (MCP) + Reconciliação (`Figma × UML × Resolução`)
**Entregável:** `docs/sfar/especificacao-sfar.md`

1. Ler via MCP do Figma **todos os frames** de **Farmacêutico** e **Médico** do protótipo de baixa fidelidade.
2. Mapear cada tela encontrada: nome da tela, perfil, elementos, campos, filtros, botões, modais e fluxos de navegação.
3. Cruzar cada tela contra `uml-sfar.drawio` e `resolucao-sfar.md`, produzindo:
   - **Glossário Canônico:** padronização definitiva de termos (ex.: "Solicitação", "Produto", "Lote", "Nota de Entrada", "Kit Cirúrgico", "Contingência", rótulos de cada `StatusSolicitacao` e `DestinacaoItem`).
   - **Tabela de Inconsistências & Lacunas:** lista objetiva de nomes divergentes, campos ausentes no Figma mas exigidos pela Resolução/UML (ex.: `numeroReceituario`, prazos de 4+4 dias / 48h / 24h / 3 dias úteis, bloqueio/suspensão de contingência e kits, `atesteTecnico`/`processoVinculado` na nota de entrada) e elementos do Figma que mencionem perfis fora do escopo (Chefia/Direção/Técnico) para realocar em `farmaceutico` ou descartar.
   - **Especificação Tela-a-Tela + Contrato de DTOs:** para cada tela, definir exatamente qual endpoint e quais campos mínimos (`*ResumoResponse`, `*DetalheResponse`, `*Request`) ela consome.
4. **Checkpoint de aprovação:** revisão rápida com você (pode usar `/grill-me`) para fechar todas as decisões de nomenclatura e escopo antes de ir para alta fidelidade.

---

### Fase 2 — Design System Real do HVU + Prompts `pen.dev` + Protótipos `.pen`
**Entregáveis:** `docs/sfar/design-tokens-hvu.md`, `docs/sfar/prompts-pen.md`, `docs/sfar/prototipos/*.pen`

1. **Extrair tokens reais do `/front` do HVU (`design-tokens-hvu.md`):**
   - Cores exatas (verde primário `#327053`, hover `#39805F`, superfície suave `#EEF8F3`, borda `#B1B1B1`, textos `#272727` / `#404040` / `#606060`, semânticas de alerta/erro/sucesso/vencimento).
   - Tipografia (`Poppins`, pesos 300/400/500/600/700, escala de títulos/labels/corpo).
   - Padrões reais de layout: `Header`, `SubHeader`, `VoltarButton`, `SearchBar`, cards, tabelas, modais, raios (`10px`/`20px`), responsividade.
2. **Gerar prompts modulares para o `pen.dev` (`prompts-pen.md`):**
   - **Prompt 0 (Base Visual):** Design Tokens HVU + Shell SFAR (`Header`/`SubHeader` Farmacêutico e Médico) + componentes reutilizáveis (badges dos 9 status, card KPI de alerta, tabela, modal de confirmação/dispensação).
   - **Prompt 1 (Farmacêutico — Dashboard & Alertas):** indicadores de estoque baixo, lotes próximos ao vencimento/vencidos, solicitações pendentes, kits aguardando montagem/devolução.
   - **Prompt 2 (Farmacêutico — Catálogo & Estoque):** Fornecedores, Produtos, Notas de Entrada, Lotes/Validade e Histórico de Movimentações.
   - **Prompt 3 (Farmacêutico — Solicitações, Controlados & Contingência):** fila com filtros, tela de análise/dispensação por lote (com campo obrigatório `numeroReceituario` para controlados), prorrogação de retirada (+4 dias) e acompanhamento de contingências (48h).
   - **Prompt 4 (Farmacêutico — Kits Cirúrgicos):** fila com indicador de prazo Art. 18, montagem/etiqueta/termo de retirada e tela de Conferência de Devolução (`BAIXA_USO`, `RETORNO_ESTOQUE`, descartes, extravio).
   - **Prompt 5 (Médico):** painel de solicitações + alertas de pendência/suspensão, formulário de Nova Solicitação (Geral / Controlado / Contingência), formulário de Novo Kit Cirúrgico (lista personalizada + data do procedimento), detalhe/acompanhamento e regularização de contingência.
3. **Executar no `pen.dev`**, salvar os `.pen` em `docs/sfar/prototipos/` e validar com o farmacêutico.

---

### Fase 3 — Fundações Técnicas (Backend + Keycloak + Migrations)
*(Pode iniciar assim que a Fase 1 for aprovada, em paralelo ao refinamento visual da Fase 2.)*

1. **Keycloak:** adicionar role `farmaceutico` e usuário dev de teste em `realm-export-dev.json` (e documentar criação no realm de produção).
2. **Migrations Flyway:** criar `V35__criar_modulo_sfar_estoque.sql` e `V36__criar_modulo_sfar_solicitacoes.sql` (retrocompatíveis, com constraints e índices).
3. **`sfar/shared/`:**
   - `ExpedienteSfarPolicy` + `PrazoUtilCalculator` (com testes unitários cobrindo 7h30–12h, 13h–16h30, janela 8h30–15h de kits, fins de semana, +4 dias úteis, +48h úteis, +3 dias úteis).
   - Camada Anticorrupção (`MedicoLookupPort`, `AnimalLookupPort`, `KeycloakFarmaciaPort`).
4. **Agregado `farmaceutico`:** entidade `Farmaceutico extends Usuario`, cadastro/perfil e segurança `@PreAuthorize("hasRole('FARMACEUTICO')")`.

---

### Fase 4 — Implementação por Fatias Verticais (Back + Testes + Front)

Cada fatia entrega **Backend (DDD + Mapper manual + DTO mínimo + Testes Testcontainers) + Frontend (`front/src/sfar/` + `front/pages/sfar/` seguindo o `.pen`)** antes de avançar para a próxima:

| Fatia | Escopo Funcional | Regras Críticas Validadas |
|---|---|---|
| **Slice 1 — Cadastros Base** | `Fornecedor` + `Produto` (CRUD, busca otimizada, opções para select) | Unicidade CNPJ/código, flags `controleEspecial`/`exigeReceituario`, estoque mínimo/máximo, desativação lógica (`ativo=false`). |
| **Slice 2 — Entradas & Estoque** | `NotaEntrada` + `Lote` + `MovimentacaoEstoque` (entrada por NF, consulta por validade/situação, ajuste de inventário, descarte) | Lock pessimista no lote, saldo nunca negativo, toda alteração grava `MovimentacaoEstoque`, atualização automática de `ESGOTADO`/`VENCIDO`. |
| **Slice 3 — Solicitação Geral & Controlados** | Abertura pelo `medico`, análise/dispensação por lote pelo `farmaceutico`, confirmação de retirada, prorrogação (+4 dias), cancelamento automático (`VENCIDA_NAO_RETIRADA`) | Portaria 344 (`numeroReceituario` obrigatório para controlados), alerta de média histórica (Art. 16), estorno ao estoque no cancelamento, log em `HistoricoSolicitacao`. |
| **Slice 4 — Contingência** | Abertura em contingência (`contingencia=true` + justificativa), atendimento imediato, regularização pelo médico em 48h úteis | Suspensão automática do benefício de contingência para o médico com pendência >48h úteis até regularizar. |
| **Slice 5 — Kits Cirúrgicos** | Solicitação com lista personalizada (24h antecedência), cálculo de prazo de montagem (Art. 18), reserva/liberação com termo, conferência de devolução (`ConferenciaDevolucaoItem`) | Receituário para controlados usados no kit, destinações (`BAIXA_USO`, `RETORNO_ESTOQUE`, `DESCARTE_AVARIA`, `DESCARTE_VALIDADE`, `EXTRAVIO_PERDA`), prazo excepcional 3 dias úteis, suspensão temporária de novos kits em atraso. |
| **Slice 6 — Notificações & Dashboards** | `Notificacao` (`SOLICITACAO`, `LOTE_VENCIMENTO`, `ESTOQUE_BAIXO`) + dashboards do Farmacêutico e do Médico | Leitura/contagem de não lidas, alertas de estoque baixo e validade, visão consolidada sem N+1. |

---

### Fase 5 — Seeders Profissionais, Testes e Checklist Pré-Merge
- [ ] Implementar `SfarSeedOrchestrator` + os 6 seeders determinísticos/idempotentes (`@Profile("dev")` + `sfar.seed.enabled=true`).
- [ ] **Testes unitários de domínio:** regras de expediente, cálculo de prazos úteis, máquina de estados de `Solicitacao`, invariantes de `Lote` e `ConferenciaDevolucaoItem`.
- [ ] **Testes de integração (Testcontainers `postgres:16.0`):**
  - Migrations `V1`–`V36` aplicadas com sucesso (`FlywayIntegrationTest`).
  - Concorrência de dispensação simultânea no mesmo `Lote` (garantindo que o lock pessimista impede saldo negativo).
  - Fluxo completo de cada categoria (`GERAL`, `MEDICAMENTOS_CONTROLADOS`, `contingencia`, `KIT_CIRURGICO`), incluindo suspensões e estornos.
  - Autorização (`medico` não acessa gestão de estoque/dispensação; `farmaceutico` não acessa fichas clínicas; `tutor`/`secretario`/`patologista` recebem `403` na SFAR).
- [ ] **Validação de build:** `cd back && ./mvnw test` e `cd front && npm run build` com exit code `0`.
- [ ] **Revisão final de DTOs:** confirmar zero vazamento de entidades, zero `ModelMapper` no pacote `sfar` e zero consultas N+1 nas telas de listagem.

---

## 8. Próximo Passo Imediato

1. Conecte o plugin/MCP do **Figma** (ou envie o link do arquivo Figma com os protótipos de baixa fidelidade).
2. Eu executo a **Fase 1** (leitura completa das telas no Figma + criação de `docs/sfar/especificacao-sfar.md` conciliando Figma × UML × Resolução).
3. Validamos juntos as inconsistências encontradas e partimos imediatamente para a **Fase 2** (`design-tokens-hvu.md` + `prompts-pen.md` prontos para o `pen.dev`).
