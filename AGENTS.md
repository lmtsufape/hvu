# AGENTS.md — GestãoHVU

> Diretrizes arquiteturais, fluxos de negócio e padrões obrigatórios do repositório **GestãoHVU** (HVU — UFAPE / LMTS).

---

## 1. Visão Geral e Restrições de Produção

Sistema web de gestão de atendimentos clínicos veterinários, laboratório de patologia (LAPA) e farmácia hospitalar (SFAR), com perfis via Keycloak (realm `lmts`):

| Role Keycloak | Responsabilidades |
|---|---|
| `tutor` | Cadastra animais (origem `HVU`) e acompanha agendamentos/fichas. |
| `medico` | Realiza consultas, cria/edita fichas clínicas dinâmicas, acompanha pacientes e abre solicitações/kits na farmácia (SFAR). |
| `secretario` | Publica vagas, gerencia agendamentos, fluxo de atendimento e contador de prontuários. |
| `patologista` | Cadastra animais `LAPA`/necropsia, laudos e análises laboratoriais. |
| `admin_lapa` | Administra usuários e dados do laboratório LAPA. |
| `farmaceutico` *(novo — SFAR)* | Gerencia estoque, lotes, notas de entrada, fornecedores, análise, dispensação, conferência de devolução e regras operacionais da farmácia (SFAR). |

### Regras Críticas de Produção (PostgreSQL populado em uso real)
- **Migrations Flyway imutáveis**: toda mudança de schema exige nova migration incremental (`V{n+1}__descricao.sql`). Nunca edite ou renomeie migrations já aplicadas.
- **Retrocompatibilidade obrigatória**: use `ADD COLUMN IF NOT EXISTS`, defaults e backfills seguros; nunca assuma tabelas vazias.
- **`ddl-auto: validate`**: nunca use `create`, `create-drop` ou `update`.
- **Seeders (`common.seeders` / `repository.seeders`)**: apenas desenvolvimento local, nunca em produção.
- **Testes de integração**: usam exclusivamente Testcontainers (`postgres:16.0`); nunca aponte para bancos compartilhados/produção.
- **Migration mais recente**: `V48__controle_fracionado_e_prontuario_inicial.sql` (próxima será `V49`).

---

## 2. Stack e Infraestrutura

| Camada | Stack Confirmada |
|---|---|
| **Backend (`/back`)** | Java 21, Spring Boot 3.5.3, Maven (`./mvnw`), Spring Data JPA / Hibernate 6.6 (`ddl-auto: validate`), PostgreSQL 16, Flyway 11.7.2, Spring Security 6 OAuth2 Resource Server + `keycloak-admin-client` 26.0.5, ModelMapper 3.2.4 + Mappers `@Component` (`FichaMapper`, `AnimalMapper`, `ConsultaMapper`, `MedicoMapper`), Jakarta Validation, springdoc-openapi 2.8.17 (`/api-doc/swagger.html`, `/api-doc/docs`), JUnit 5 + Testcontainers 1.21.2 + Mockito 5. |
| **Frontend (`/front`)** | Next.js 13.5.6 (**Pages Router** em `pages/`; **não** usar `src/app/`), React 18.2 (JS/JSX sem TypeScript), Axios 1.5.1, Bootstrap 5.3.3 + `react-bootstrap` + CSS Modules (`*.module.css`) + Tailwind, `react-toastify`, `@react-pdf/renderer`, `jspdf`, `react-konva`, alias `@/*` → `./src/*`. |
| **Docker Compose** | `backend` (8081), `frontend` (3000), `backend-db` (host 5433 → 5432), `keycloak` (8080), `keycloak-db` (host 5434 → 5432). |

---

## 3. Arquitetura e Camadas

### Backend (`br.edu.ufape.hvu`)
`Controller (@RestController)` → `Facade (@Service / @Transactional)` → `ServiceInterface / Service` → `Repository (JpaRepository)` → PostgreSQL 16.
- **Controllers**: finos, injetam apenas `Facade`, validam entrada com `@Valid` / `@Validated` e protegem rotas com `@PreAuthorize("hasRole(...)")` ou `hasAnyRole(...)` (roles em MAIÚSCULAS). Extraem `idSession` via `((Jwt) SecurityContextHolder.getContext().getAuthentication().getPrincipal()).getSubject()`.
- **Facade**: orquestrador único de casos de uso, regras de negócio, autorização fina de posse (`!recurso.getUserId().equals(idSession) && !keycloakService.hasRoleSecretario(idSession)`), locks de concorrência e mapeamento para DTOs. Métodos de escrita sempre `@Transactional`.
- **Services**: operações granulares de persistência/consulta; lançam `IdNotFoundException` / `ResourceNotFoundException` quando ausente; não decidem regras de posse.
- **DTOs / Mappers**: preferir DTOs planos com IDs (`animalId`) e mappers manuais `@Component`. Em `ModelMapper`, sempre ignorar ID em updates (`.addMappings(m -> m.skip(Entidade::setId))`) e usar o bean singleton `SpringApplicationContext.getBean("modelMapper")` (nunca `new ModelMapper()` por instância).
- **Exceções (`GlobalExceptionHandler`)**: `BusinessException` / `IllegalArgumentException` / `IllegalStateException` (400), `KeycloakAuthenticationException` (401), `ForbiddenOperationException` (403), `IdNotFoundException` / `ResourceNotFoundException` (404), `DuplicateAccountException` (409). Mensagens sempre em PT-BR.

### Frontend (`/front`)
`pages/{feature}/index.js` → `src/components/{Nome}/index.js (+ index.module.css)` → `services/{entidade}Service.js` → `common/http-common-back` (Axios com Bearer token).
- Páginas extraem IDs de rota/query e passam explicitamente via props aos componentes; componentes não devem recorrer a `localStorage` ou scraping de URL como fallback de IDs.
- Nunca use `.toISOString().slice(0, 10)` para datas locais (causa retrocesso de 1 dia em GMT-3); formate com `getFullYear()`, `getMonth() + 1` e `getDate()`.
- Proteja ações de escrita contra duplo clique com estado `isSubmitting`.

---

## 4. Entidades e Fluxos de Negócio Críticos

### 4.1 Usuários e Animais
- `Usuario` usa `@Inheritance(strategy = InheritanceType.JOINED)` (`Tutor`, `Medico`, `Secretario`, `Patologista`, `AdminLapa` e, no módulo SFAR, `Farmaceutico` com `crf`); `userId` armazena o UUID do Keycloak.
- **Cadastro de Tutor (`POST /api/v1/tutor`, público)**: valida duplicidade de CPF/e-mail, cria no Keycloak com role `tutor` e persiste no banco; em falha local, executa rollback compensatório no Keycloak (`keycloakService.deleteUser`).
- **Cadastro de Animal**: por tutor (`POST /api/v1/animal`, `TUTOR`) obriga `origemAnimal = OrigemAnimal.HVU` e tipo padrão `COMUM`; por patologista (`POST /api/v1/animal/patologista`) vincula a LAPA/necropsia.
- **Listagem otimizada de pacientes (`GET /api/v1/animal/pacientes`)**: `@PreAuthorize("hasAnyRole('SECRETARIO', 'PATOLOGISTA', 'MEDICO')")`, parâmetros opcionais `nome`, `raca`, `origem`. Retorna `PacienteFlatResponse(animalId, animalNome, especieNome, racaNome)` via JPQL constructor com `LEFT JOIN` (sem N+1). Consumido por `PacientesByMedico` e `PacientesBySecretario` via `getPacientes()` em `front/services/animalService.js`.

### 4.2 Prontuários (`CodigoProntuarioService`)
- Formato: `COMUM` → numérico com mínimo 3 dígitos (`001`, `1050`); `SILVESTRE` → mesmo número + sufixo `SIL` (`001SIL`).
- O animal **não** recebe prontuário no cadastro inicial; recebe atomicamente na **primeira ficha clínica** (`!fichaServiceInterface.existsByAnimalId(animal.getId())`), independente de agendamentos.
- Usa lock pessimista (`PESSIMISTIC_WRITE`) em `Animal` e no singleton `ContadorProntuario`. Exige configuração prévia do valor inicial pelo secretário (`POST /api/v1/animal/prontuario/valor-inicial`).
- Alteração posterior de `tipo` em `Facade.updateAnimal` sincroniza o sufixo mantendo o número base sem sobrescrever códigos existentes.

### 4.3 Fichas Clínicas (Desacopladas de Agendamento)
- **Modelo**: `Ficha` possui vínculo obrigatório com `Animal` (`animal_id`) e `Medico` (`medico_id`, autor da ficha), e `conteudo` em `jsonb` para os 15+ tipos de ficha. **Não possui relação com `Agendamento` nem coluna `medico_responsavel_id`** (removido `agendamento_id` na `V34`, com backfill de segurança em `medico_id` apenas quando nulo em fichas legadas pré-V28).
- **Contratos**:
  - Entrada (`POST /api/v1/ficha`, `PATCH /api/v1/ficha/{id}`): `FichaCreateRequest` com `@JsonIgnoreProperties(ignoreUnknown = false)` exigindo apenas ID plano `animalId` (`@NotNull`, `@Positive`), `nome`, `conteudo`, `dataHora`.
  - Frontend (`front/services/fichaService.js`): `normalizeFichaPayload` valida e rejeita objetos aninhados (`animal` / `agendamento`), sem fallback de URL ou `localStorage`.
  - Saída: `FichaDetailResponse` / `FichaResponse` expõem `medico` e `animalId`.
- **Autorização**: `MEDICO` para criar/editar/excluir; `MEDICO` e `PATOLOGISTA` para consultas gerais; `MEDICO`, `PATOLOGISTA` e `TUTOR` para `GET /api/v1/ficha/animal/{animalId}`.

### 4.4 Vagas e Agendamentos (Concorrência)
- **Publicação em lote (`POST /api/v1/vaga/turno`)**:
  - Serializada via `vagaRepository.acquirePublicationLock(733101L)` (`pg_advisory_xact_lock`).
  - Limites rígidos: máx. **16 vagas/dia** e **8 vagas/turno** (desconsiderando status `"Cancelado"`). Ignora finais de semana e rejeita horários no passado. Processamento dia a dia tolerante a falhas parciais com retorno de detalhamento exibido na UI (`GerenciarVagas`).
- **Criação individual (`saveVaga`)**: lock pessimista em `medicoRepository.findByIdWithLock(id)` + checagem `existsByDataHoraAndMedicoId`.
- **V33 (`V33__adicionar_unique_vaga_data_hora_medico.sql`)**: cria índice único condicional `uq_vaga_data_hora_medico` em `vaga (data_hora, medico_id)` somente se não houver duplicatas pré-existentes no banco.
- **Agendamento (`POST /api/v1/agendamento/vaga/{idVaga}`, `SECRETARIO` / `TUTOR`)**: lock pessimista na vaga (`findVagaByIdWithLock`), rejeita vaga ocupada (`BusinessException("vaga.ocupada")`), exige animal `HVU` e sem óbito; vincula `vaga.agendamento` e status `"Agendado"`.
- **Exclusão/Cancelamento (`deleteAgendamento`)**: desvincula `vaga` (status → `"Disponível"`), desvincula `cancelamentos` e executa cancelamento lógico (`StatusAgendamentoEVaga.Cancelado` em `AgendamentoService`), sem bloqueio por fichas clínicas.

### 4.5 Módulo Farmácia — SFAR *(concluído — `[EP01]`–`[EP10]`)*
Referências em `docs/sfar/`: `docs/sfar/resolucao-sfar.md` (Resolução do Conselho Hospitalar do HVU/UFAPE), `docs/sfar/uml-sfar.drawio`, `docs/sfar/PLANO_DE_ACAO_SFAR.md` e protótipos de baixa fidelidade no Figma (validados pelo farmacêutico).

- **Arquitetura DDD isolada (SFAR — `[EP01]`–`[EP10]` + Fase 5 Autonomia Operacional 100% concluídos)**: backend em `br.edu.ufape.hvu.sfar/{shared,farmaceutico,medico,configuracao,fornecedor,produto,estoque,solicitacao,notificacao,relatorio}` (endpoints `/api/v1/sfar/*`, mappers manuais `@Component`, DTOs `record` mínimos por tela, zero `ModelMapper`, sem novos métodos na `Facade.java`, `ConfiguracaoSfarService` + `RotinasSfarService` + `ExpedienteSfarPolicy` + `PrazoUtilCalculator`, `MedicoSfarService` + `ContaSfarController`, `ModeloKitService`, `ReservaKitItem` sem baixa duplicada, `ConferenciaDevolucaoItem`, `NotificacaoService`, `RelatorioSfarService`, `NotaFiscalPdfStorage` em volume `sfar_nf_pdfs`, `SfarSchedulingConfig` + `EstoqueScheduler` + `SolicitacaoScheduler`) e frontend em `front/src/sfar/` + `front/pages/sfar/` (`/sfar/farmaceutico`, `/solicitacoes`, `/solicitacoes/[id]`, `/contingencia`, `/kits/[id]/conferencia`, `/modelos-kit`, `/produtos`, `/fornecedores`, `/notas-entrada`, `/notas-entrada/nova`, `/estoque`, `/acessos`, `/notificacoes`, `/relatorios`, `/equipe`, `/medicos`, `/configuracoes`, `/sfar/medico`, `/nova-solicitacao`, `/controlados`, `/contingencia`, `/novo-kit`, `/devolucao`, `/sfar/medico/solicitacoes`, `/sfar/medico/solicitacoes/[id]`, `/sfar/medico/notificacoes`; Design System SFAR, fundo `#FFFFFF`, `AppSidebar` vertical unificada, `NotificacaoDropdown`, `AlterarMinhaSenhaModal`, gráficos `recharts`, PDF/Excel/impressão via `jspdf`, 100% ícones FontAwesome, zero emojis e zero citações de artigos/portarias na UI). Seeders extensíveis (`SfarSeeder` + `SfarSeedOrchestrator`) sob `@Profile({"dev", "docker"})` + `sfar.seed.enabled=true`; primeiro acesso autenticado via Keycloak (`/primeiro-acesso`) e bootstrap opcional via `SFAR_BOOTSTRAP_FARMACEUTICO_*`.
- **Escopo de perfis (decisão de projeto)**: **somente `farmaceutico` (novo) e `medico` (já existente)**. **Não** criar perfis de Chefia SFAR, Diretoria do HVU, Técnico ou Servidor, e **`secretario` não possui acesso à SFAR**. Todas as aprovações, análises, prorrogações, dispensações, conferências e controles de estoque da resolução ficam no perfil `farmaceutico`; todas as requisições (gerais, controlados, contingência e kits cirúrgicos) ficam no perfil `medico`.
- **Entidades novas (`uml-sfar.drawio`)**:
  - `Farmaceutico` (`extends Usuario`, `crf`), `Fornecedor` (`cnpj`, `razaoSocial`, `nomeFantasia`, `ativo`), `NotaEntrada` (`numeroNotaFiscal`, `serie`, `dataEmissao`, `dataRecebimento`, `valorTotal`, `processoVinculado`, `atesteTecnico`).
  - `Produto` (`codigo`, `nome`, `categoria: CategoriaProduto`, `unidadeMedida: UnidadeMedida`, `controleEspecial`, `exigeReceituario`, `estoqueMinimo`, `estoqueMaximo`, `documentoRegistro`, `ativo`) e `Lote` (`numeroLote`, `fabricante`, `dataFabricacao`, `dataValidade`, `quantidadeInicial`, `quantidadeAtual`, `valorUnitarioCompra`, `situacao: SituacaoLote`).
  - `MovimentacaoEstoque` (`dataHora`, `tipoMovimentacao: TipoMovimentacao`, `quantidade`, `motivo`, `observacao`, `referenciaId`) — trilha de auditoria obrigatória de todas as entradas, saídas, devoluções, descartes, ajustes e reservas.
  - `Solicitacao` (`numeroProtocolo`, `categoria: CategoriaSolicitacao`, `status: StatusSolicitacao`, `contingencia`, `justificativaContingencia`, `prazoRegularizacaoContingencia`, `dataCriacao`, `dataProcedimento`, `prazoMontagem`, `dataLimiteRetirada`, `dataLimiteDevolucaoKit`, `observacoesMedico`, `observacoesFarmaceutico`), `ItemSolicitacao`, `DispensacaoItem` (com `numeroReceituario`), `ConferenciaDevolucaoItem` (`destinacao: DestinacaoItem`, `reintegradoAoEstoque`, `regularizadoNoPrazo`), `HistoricoSolicitacao` e `Notificacao` (`tipoReferencia: TipoReferenciaNotificacao`).
  - Reaproveita `Medico` (solicitante) e `Animal` (paciente, quando aplicável). Todos os enums persistidos com `@Enumerated(EnumType.STRING)`.
- **Regras de negócio críticas da Resolução SFAR**:
  1. **Expediente (Art. 4º)**: seg–sex, 7h30–12h e 13h–16h30; solicitações fora do expediente vão para o próximo dia útil, salvo situação atípica justificada pelo `medico` e autorizada pelo `farmaceutico`.
  2. **Estoque e rastreabilidade (Art. 8º, 13º, 14º)**: controle por lote e validade (`DISPONIVEL`, `QUARENTENA`, `VENCIDO`, `ESGOTADO`), alertas de `ESTOQUE_BAIXO` e `LOTE_VENCIMENTO` via `Notificacao`, e log imutável em `MovimentacaoEstoque` e `HistoricoSolicitacao`.
  3. **Medicamentos controlados (Art. 13º — Portaria SVS/MS 344/1998)**: produtos com `controleEspecial` / `exigeReceituario` exigem registro de `numeroReceituario` na dispensação (e também para controlados usados em kits cirúrgicos) com rastreabilidade específica.
  4. **Fluxo 1 — Solicitação Geral (Art. 10º, 14º–16º, 24º-I)**: `medico` solicita → `farmaceutico` analisa/dispensa → retirada em até **4 dias úteis** (prorrogável por +4 dias pelo `farmaceutico` com justificativa) → não retirada gera cancelamento automático (`VENCIDA_NAO_RETIRADA`) com retorno ao estoque. Coibir reserva pessoal acima da média histórica sem justificativa.
  5. **Fluxo 2 — Contingência (Art. 11º, 24º-II)**: urgência assistencial ou indisponibilidade do sistema (`contingencia = true` + justificativa); atendimento imediato pelo `farmaceutico`; `medico` deve regularizar em até **48h úteis**, sob pena de **suspensão do benefício de contingência** até regularizar.
  6. **Fluxo 3 — Kit Cirúrgico (Art. 17º–22º, 24º-III)**: `medico` envia lista personalizada com **24h de antecedência** (`dataProcedimento`); montagem segue o Art. 18 (recebidas entre 8h30 e 15h: até 24h; fora da janela: próximo expediente, salvo urgência autorizada pelo `farmaceutico`); após o procedimento, devolução obrigatória para conferência (`ConferenciaDevolucaoItem`: `BAIXA_USO`, `RETORNO_ESTOQUE`, `DESCARTE_AVARIA`, `DESCARTE_VALIDADE`, `EXTRAVIO_PERDA`; prazo excepcional de devolução até **3 dias úteis** com justificativa); devolução fora do prazo gera notificação e **suspensão temporária de novos kits** para o médico até regularização.

---

## 5. Suíte de Testes e Comandos

| Classe / Grupo | Escopo |
|---|---|
| `VagaAgendamentoIntegrationTest` (7) | Concorrência de publicação semanal/turno, advisory lock, duplicidade, lock pessimista em agendamento e ciclo Disponível ↔ Agendado ↔ Cancelado. |
| `CodigoProntuarioIntegrationTest` (5) | Geração atômica COMUM/SILVESTRE, concorrência, alteração de tipo e independência de agendamento histórico. |
| `AnimalServiceTest` (4) | Unitários de busca/erro de animal e `findPacientesFlat` (com/sem origem). |
| `FlywayIntegrationTest` (4) | Contexto, aplicação das `>= 46` migrations (`farmaceutico` com `ativo`, `sfar_configuracao`, `sfar_feriado`, `sfar_perfil_solicitante`, `produto`, `fornecedor`, `sfar_nota_entrada`, `sfar_lote`, `sfar_movimentacao_estoque`, `sfar_acesso_fisico`, `sfar_protocolo_contador`, `sfar_solicitacao` com `setor` e `paciente_avulso`, `sfar_item_solicitacao`, `sfar_dispensacao_item`, `sfar_historico_solicitacao`, `sfar_reserva_kit_item`, `sfar_modelo_kit`, `sfar_modelo_kit_item`, `sfar_devolucao_item_medico`, `sfar_conferencia_devolucao_item`, `sfar_notificacao`) e integridade de `ficha`. |
| `FichaResponseIntegrationTest` (1) + `HvuApplicationTests` (1) | Serialização de `FichaResponse` e sanidade do contexto Spring Boot. |
| **Testes SFAR Unitários** (`sfar/**`) | `FarmaceuticoServiceTest`, `FarmaceuticoMapperTest`, `FarmaceuticoBootstrapRunnerTest`, `FornecedorServiceTest`, `FornecedorMapperTest`, `ProdutoServiceTest`, `ProdutoMapperTest`, `CnpjValidatorTest`, `SfarSeedOrchestratorTest`, `NotaFiscalPdfStorageTest`, `EstoqueServiceTest`, `ExpedienteEPrazoCalculatorTest`, `SolicitacaoDomainTest`, `ConfiguracaoSfarDomainTest`. |
| **Testes SFAR Integração** (`sfar/**`) | `FarmaceuticoIntegrationTest`, `MedicoSfarIntegrationTest`, `ConfiguracaoSfarIntegrationTest`, `FornecedorIntegrationTest`, `ProdutoIntegrationTest`, `EstoqueIntegrationTest`, `SolicitacaoIntegrationTest`, `SolicitacaoEspecialEDevolucaoIntegrationTest`, `NotificacaoERelatorioIntegrationTest` (CRUD, primeiro acesso Keycloak, gestão de médicos/senhas, configurações/feriados/rotinas manuais, PDF, ciclo completo de solicitações/controlados/contingência/kits/devoluções, notificações automáticas, relatórios gerenciais e livro de controlados, concorrência real com `PESSIMISTIC_WRITE`, matriz `403` entre todos os 6 perfis). |
| **Testes SFAR Frontend** (`node --test`) | `produtoUtils.test.js`, `fornecedorUtils.test.js`, `farmaceuticoUtils.test.js`, `estoqueUtils.test.js`, `solicitacaoUtils.test.js`, `relatorioUtils.test.js`, `medicoSfarUtils.test.js`, `configuracaoSfarUtils.test.js`. |

```bash
# Backend
cd back && ./mvnw -q test-compile           # Compilação rápida (main + test)
cd back && ./mvnw test                      # Todos os testes (requer Docker p/ Testcontainers)
cd back && ./mvnw test -Dtest=NomeDaClasse  # Teste específico

# Frontend
cd front && npm run build                   # Validação obrigatória de build (Pages Router)
cd front && npm run lint                    # Linter

# Infra local
docker compose up -d --build
```

---

## 6. Regras de Trabalho e Dívidas Técnicas Conhecidas

### Regras para IA / Devs
1. Mudanças mínimas, incrementais e fiéis aos padrões vigentes (sem novos frameworks/dependências sem aprovação).
2. Código, validações, erros e comentários em **PT-BR**; commits em Conventional Commits (`tipo(escopo): descrição`).
3. Nunca reduza `@PreAuthorize`, nunca comite segredos/`.env`/`application.yml` e nunca edite migrations aplicadas.
4. Ao alterar contratos de API, atualize `front/services/` na mesma entrega e valide `mvnw test-compile` + `npm run build`.
5. Ao investigar bugs, identifique a causa raiz no código antes de propor correção.

### Dívidas Técnicas Conhecidas
- `KeycloakService`: credenciais administrativas hardcoded devem migrar para variáveis de ambiente.
- `Facade.java`: classe extensa (~2300 linhas); futuras refatorações podem decompor por domínio mantendo os controllers estáveis.
- `V33`: conferir se há vagas duplicadas no banco alvo antes do boot para garantir criação do índice `uq_vaga_data_hora_medico` (caso contrário, exigirá limpeza + nova migration `V35`).
- `GlobalExceptionHandler`: inclui `stackTrace` na resposta — garantir desativação em produção.
- `front/src/app/`: resíduo legado de `create-next-app`; não adicionar rotas lá.
- Endpoints legados (ex.: `getAnimalsByOrigemAnimal`) ainda retornam entidades diretas; manter DTOs em novas entregas.
