package br.edu.ufape.hvu;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles("test")
@Testcontainers
@SpringBootTest
class FlywayIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16.0")
            .withDatabaseName("hvu_test")
            .withUsername("postgres")
            .withPassword("password")
            .withUrlParam("stringtype", "unspecified");

    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void contextLoads() {
    }

    @Test
    void flywayAplicouTodasAsMigracoes() {
        Integer migracoesAplicadas = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history WHERE success = true",
                Integer.class);

        assertThat(migracoesAplicadas)
                .as("Quantidade de migrações Flyway aplicadas com sucesso")
                .isNotNull()
                .isGreaterThanOrEqualTo(48);
    }

    @Test
    void moduloSfarPossuiTabelaFarmaceuticoEColunasCatalogoEvoluidas() {
        Integer tabelaFarmaceutico = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM information_schema.tables
                WHERE table_schema = 'public'
                  AND table_name = 'farmaceutico'
                """,
                Integer.class);
        Integer colunasProdutoSfar = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM information_schema.columns
                WHERE table_schema = 'public'
                  AND table_name = 'produto'
                  AND column_name IN ('controle_especial', 'exige_receituario', 'estoque_minimo', 'estoque_maximo')
                """,
                Integer.class);
        Integer colunaNomeFantasia = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM information_schema.columns
                WHERE table_schema = 'public'
                  AND table_name = 'fornecedor'
                  AND column_name = 'nome_fantasia'
                """,
                Integer.class);

        assertThat(tabelaFarmaceutico).isEqualTo(1);
        assertThat(colunasProdutoSfar).isEqualTo(4);
        assertThat(colunaNomeFantasia).isEqualTo(1);

        Integer tabelasEstoqueSfar = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM information_schema.tables
                WHERE table_schema = 'public'
                  AND table_name IN ('sfar_nota_entrada', 'sfar_lote', 'sfar_movimentacao_estoque', 'sfar_acesso_fisico')
                """,
                Integer.class);
        assertThat(tabelasEstoqueSfar).isEqualTo(4);

        Integer tabelasSolicitacoesSfar = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM information_schema.tables
                WHERE table_schema = 'public'
                  AND table_name IN (
                      'sfar_protocolo_contador',
                      'sfar_solicitacao',
                      'sfar_item_solicitacao',
                      'sfar_dispensacao_item',
                      'sfar_historico_solicitacao'
                  )
                """,
                Integer.class);
        assertThat(tabelasSolicitacoesSfar).isEqualTo(5);

        Integer tabelasEspeciaisDevolucoes = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM information_schema.tables
                WHERE table_schema = 'public'
                  AND table_name IN (
                      'sfar_reserva_kit_item',
                      'sfar_modelo_kit',
                      'sfar_modelo_kit_item',
                      'sfar_devolucao_item_medico',
                      'sfar_conferencia_devolucao_item'
                  )
                """,
                Integer.class);
        assertThat(tabelasEspeciaisDevolucoes).isEqualTo(5);

        Integer tabelaNotificacao = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM information_schema.tables
                WHERE table_schema = 'public'
                  AND table_name = 'sfar_notificacao'
                """,
                Integer.class);
        assertThat(tabelaNotificacao).isEqualTo(1);

        Integer colunaSetorSolicitacao = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM information_schema.columns
                WHERE table_schema = 'public'
                  AND table_name = 'sfar_solicitacao'
                  AND column_name = 'setor'
                """,
                Integer.class);
        assertThat(colunaSetorSolicitacao).isEqualTo(1);

        Integer colunaAtivoFarmaceutico = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM information_schema.columns
                WHERE table_schema = 'public'
                  AND table_name = 'farmaceutico'
                  AND column_name = 'ativo'
                """,
                Integer.class);
        assertThat(colunaAtivoFarmaceutico).isEqualTo(1);

        Integer tabelasAutonomia = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM information_schema.tables
                WHERE table_schema = 'public'
                  AND table_name IN ('sfar_configuracao', 'sfar_feriado')
                """,
                Integer.class);
        assertThat(tabelasAutonomia).isEqualTo(2);

        Integer singletonConfig = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sfar_configuracao WHERE id = 1",
                Integer.class);
        assertThat(singletonConfig).isEqualTo(1);

        Integer colunaPacienteAvulso = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM information_schema.columns
                WHERE table_schema = 'public'
                  AND table_name = 'sfar_solicitacao'
                  AND column_name = 'paciente_avulso'
                """,
                Integer.class);
        assertThat(colunaPacienteAvulso).isEqualTo(1);

        Integer tabelaPerfilSolicitante = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM information_schema.tables
                WHERE table_schema = 'public'
                  AND table_name = 'sfar_perfil_solicitante'
                """,
                Integer.class);
        assertThat(tabelaPerfilSolicitante).isEqualTo(1);

        Integer colunasV47 = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM information_schema.columns
                WHERE table_schema = 'public'
                  AND (
                      (table_name = 'sfar_feriado' AND column_name = 'data_fim')
                      OR (table_name = 'sfar_solicitacao' AND column_name IN ('paciente_avulso_dados', 'data_hora_ocorrencia'))
                  )
                """,
                Integer.class);
        assertThat(colunasV47).isEqualTo(3);

        Integer colunasV48 = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM information_schema.columns
                WHERE table_schema = 'public'
                  AND (
                      (table_name = 'produto' AND column_name IN ('fracionavel', 'conteudo_por_unidade', 'unidade_conteudo'))
                      OR (table_name = 'sfar_lote' AND column_name IN ('conteudo_por_unidade', 'unidade_conteudo', 'conteudo_aberto_atual'))
                      OR (table_name = 'sfar_movimentacao_estoque' AND column_name = 'unidade_movimentada')
                      OR (table_name = 'contador_prontuario' AND column_name = 'valor_inicial')
                  )
                """,
                Integer.class);
        assertThat(colunasV48).isEqualTo(8);
    }

    @Test
    void fichaNaoPossuiColunaOuConstraintDeAgendamentoNemMedicoResponsavel() {
        Integer colunas = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM information_schema.columns
                WHERE table_schema = 'public'
                  AND table_name = 'ficha'
                  AND column_name IN ('agendamento_id', 'medico_responsavel_id')
                """,
                Integer.class);
        Integer constraints = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM pg_constraint
                WHERE conrelid = 'public.ficha'::regclass
                  AND conname IN ('fk_ficha_agendamento', 'fk_ficha_medico_responsavel')
                """,
                Integer.class);

        assertThat(colunas).isZero();
        assertThat(constraints).isZero();
    }
}
