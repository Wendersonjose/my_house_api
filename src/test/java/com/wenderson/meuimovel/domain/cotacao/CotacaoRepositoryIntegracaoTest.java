package com.wenderson.meuimovel.domain.cotacao;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class CotacaoRepositoryIntegracaoTest {

    @Autowired
    private CotacaoRepository repository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    private UUID familiaId;
    private UUID outraFamiliaId;

    private UUID manutencaoId;
    private UUID outraManutencaoId;

    private UUID fornecedorId;
    private UUID outroFornecedorId;

    @BeforeEach
    void prepararDados() {

        // Garantir que estamos utilizando o banco de testes.

        String bancoAtual = jdbcTemplate.queryForObject(
                "SELECT current_database()",
                String.class
        );

        assertEquals(
                "meu_imovel_test",
                bancoAtual,
                "Os testes devem utilizar exclusivamente o banco de testes."
        );

        // Criar duas familias independentes.

        familiaId = criarFamilia();

        outraFamiliaId = criarFamilia();

        // Criar uma manutencao para cada familia.

        manutencaoId = criarManutencao(familiaId);

        outraManutencaoId = criarManutencao(
                outraFamiliaId
        );

        // Criar um fornecedor para cada familia.

        fornecedorId = criarFornecedor(familiaId);

        outroFornecedorId = criarFornecedor(
                outraFamiliaId
        );
    }

    // ==========================================
    // 01 - BUSCAR COTACAO PERSISTIDA
    // ==========================================

    @Test
    void deveBuscarCotacaoPersistidaNoPostgreSQL() {

        UUID cotacaoId = criarCotacao(
                familiaId,
                manutencaoId,
                fornecedorId,
                false
        );

        entityManager.clear();

        Cotacao cotacao = repository
                .findByIdAndFamiliaId(
                        cotacaoId,
                        familiaId
                )
                .orElseThrow();

        assertEquals(cotacaoId, cotacao.getId());

        assertEquals(familiaId, cotacao.getFamiliaId());

        assertEquals(
                manutencaoId,
                cotacao.getManutencaoId()
        );

        assertEquals(
                fornecedorId,
                cotacao.getFornecedorId()
        );

        assertEquals(
                new BigDecimal("100.00"),
                cotacao.getValorTotal()
        );

        assertFalse(cotacao.isSelecionada());
    }

    // ==========================================
    // 02 - SELECAO MULTIPLA
    // ==========================================

    @Test
    void devePersistirMultiplasCotacoesSelecionadas() {

        UUID primeiroFornecedorId = fornecedorId;

        UUID segundoFornecedorId = criarFornecedor(
                familiaId
        );

        UUID primeiraCotacaoId = criarCotacao(
                familiaId,
                manutencaoId,
                primeiroFornecedorId,
                false
        );

        UUID segundaCotacaoId = criarCotacao(
                familiaId,
                manutencaoId,
                segundoFornecedorId,
                false
        );

        Cotacao primeiraCotacao = repository
                .buscarParaAtualizacao(
                        primeiraCotacaoId,
                        familiaId
                )
                .orElseThrow();

        primeiraCotacao.selecionar();

        repository.flush();

        Cotacao segundaCotacao = repository
                .buscarParaAtualizacao(
                        segundaCotacaoId,
                        familiaId
                )
                .orElseThrow();

        segundaCotacao.selecionar();

        repository.flush();

        entityManager.clear();

        Cotacao primeiraPersistida = repository
                .findByIdAndFamiliaId(
                        primeiraCotacaoId,
                        familiaId
                )
                .orElseThrow();

        Cotacao segundaPersistida = repository
                .findByIdAndFamiliaId(
                        segundaCotacaoId,
                        familiaId
                )
                .orElseThrow();

        assertTrue(primeiraPersistida.isSelecionada());

        assertTrue(segundaPersistida.isSelecionada());

        Long quantidadeSelecionadas =
                jdbcTemplate.queryForObject(
                        """
                        SELECT COUNT(*)
                        FROM financas.fin_cotacao
                        WHERE familia_id = ?
                          AND manutencao_id = ?
                          AND selecionada = TRUE
                        """,
                        Long.class,
                        familiaId,
                        manutencaoId
                );

        assertEquals(2L, quantidadeSelecionadas);
    }

    // ==========================================
    // 03 - DESMARCACAO INDEPENDENTE
    // ==========================================

    @Test
    void deveDesmarcarCotacaoSemAlterarAsDemais() {

        UUID primeiraCotacaoId = criarCotacao(
                familiaId,
                manutencaoId,
                fornecedorId,
                true
        );

        UUID segundoFornecedorId = criarFornecedor(
                familiaId
        );

        UUID segundaCotacaoId = criarCotacao(
                familiaId,
                manutencaoId,
                segundoFornecedorId,
                true
        );

        Cotacao primeiraCotacao = repository
                .buscarParaAtualizacao(
                        primeiraCotacaoId,
                        familiaId
                )
                .orElseThrow();

        primeiraCotacao.desmarcarSelecao();

        repository.flush();

        entityManager.clear();

        Cotacao primeiraPersistida = repository
                .findByIdAndFamiliaId(
                        primeiraCotacaoId,
                        familiaId
                )
                .orElseThrow();

        Cotacao segundaPersistida = repository
                .findByIdAndFamiliaId(
                        segundaCotacaoId,
                        familiaId
                )
                .orElseThrow();

        assertFalse(primeiraPersistida.isSelecionada());

        assertTrue(segundaPersistida.isSelecionada());

        Long quantidadeSelecionadas =
                jdbcTemplate.queryForObject(
                        """
                        SELECT COUNT(*)
                        FROM financas.fin_cotacao
                        WHERE familia_id = ?
                          AND manutencao_id = ?
                          AND selecionada = TRUE
                        """,
                        Long.class,
                        familiaId,
                        manutencaoId
                );

        assertEquals(1L, quantidadeSelecionadas);
    }

    // ==========================================
    // 04 - ISOLAMENTO ENTRE FAMILIAS
    // ==========================================

    @Test
    void naoDeveEncontrarCotacaoDeOutraFamilia() {

        UUID cotacaoId = criarCotacao(
                familiaId,
                manutencaoId,
                fornecedorId,
                false
        );

        entityManager.clear();

        var resultado = repository
                .findByIdAndFamiliaId(
                        cotacaoId,
                        outraFamiliaId
                );

        assertTrue(resultado.isEmpty());

        var resultadoComBloqueio = repository
                .buscarParaAtualizacao(
                        cotacaoId,
                        outraFamiliaId
                );

        assertTrue(resultadoComBloqueio.isEmpty());

        assertTrue(
                repository.findByIdAndFamiliaId(
                        cotacaoId,
                        familiaId
                ).isPresent()
        );
    }

    // ==========================================
    // 05 - LISTAGEM POR FAMILIA E MANUTENCAO
    // ==========================================

    @Test
    void deveListarSomenteCotacoesDaFamiliaEManutencao() {

        UUID primeiraCotacaoId = criarCotacao(
                familiaId,
                manutencaoId,
                fornecedorId,
                false
        );

        UUID segundoFornecedorId = criarFornecedor(
                familiaId
        );

        UUID segundaCotacaoId = criarCotacao(
                familiaId,
                manutencaoId,
                segundoFornecedorId,
                false
        );

        UUID manutencaoDaMesmaFamilia =
                criarManutencao(familiaId);

        criarCotacao(
                familiaId,
                manutencaoDaMesmaFamilia,
                fornecedorId,
                false
        );

        criarCotacao(
                outraFamiliaId,
                outraManutencaoId,
                outroFornecedorId,
                false
        );

        entityManager.clear();

        var cotacoes = repository
                .findAllByFamiliaIdAndManutencaoIdOrderByDataCotacaoDesc(
                        familiaId,
                        manutencaoId
                );

        assertEquals(2, cotacoes.size());

        assertTrue(
                cotacoes.stream()
                        .allMatch(cotacao ->
                                familiaId.equals(
                                        cotacao.getFamiliaId()
                                )
                        )
        );

        assertTrue(
                cotacoes.stream()
                        .allMatch(cotacao ->
                                manutencaoId.equals(
                                        cotacao.getManutencaoId()
                                )
                        )
        );

        assertTrue(
                cotacoes.stream()
                        .anyMatch(cotacao ->
                                primeiraCotacaoId.equals(
                                        cotacao.getId()
                                )
                        )
        );

        assertTrue(
                cotacoes.stream()
                        .anyMatch(cotacao ->
                                segundaCotacaoId.equals(
                                        cotacao.getId()
                                )
                        )
        );
    }

    // ==========================================
    // 06 - FORNECEDOR DE OUTRA FAMILIA
    // ==========================================

    @Test
    void deveImpedirCotacaoComFornecedorDeOutraFamilia() {

        var exception = assertThrows(
                DataIntegrityViolationException.class,
                () -> criarCotacao(
                        familiaId,
                        manutencaoId,
                        outroFornecedorId,
                        false
                )
        );

        assertTrue(
                exception.getMostSpecificCause()
                        .getMessage()
                        .contains("fk_cotacao_fornecedor")
        );
    }

    // ==========================================
    // 07 - MANUTENCAO DE OUTRA FAMILIA
    // ==========================================

    @Test
    void deveImpedirCotacaoComManutencaoDeOutraFamilia() {

        var exception = assertThrows(
                DataIntegrityViolationException.class,
                () -> criarCotacao(
                        familiaId,
                        outraManutencaoId,
                        fornecedorId,
                        false
                )
        );

        assertTrue(
                exception.getMostSpecificCause()
                        .getMessage()
                        .contains("fk_cotacao_manutencao")
        );
    }

    // ==========================================
    // METODOS AUXILIARES
    // ==========================================

    private UUID criarFamilia() {

        UUID id = UUID.randomUUID();

        jdbcTemplate.update(
                """
                INSERT INTO financas.fin_familia (
                    id,
                    nome
                )
                VALUES (?, ?)
                """,
                id,
                "Familia de teste"
        );

        return id;
    }

    private UUID criarMembro(UUID familiaId) {

        UUID usuarioId = UUID.randomUUID();

        jdbcTemplate.update(
                """
                INSERT INTO financas.fin_membro (
                    familia_id,
                    usuario_id,
                    nome_exibicao,
                    papel,
                    ativo
                )
                VALUES (?, ?, ?, ?, ?)
                """,
                familiaId,
                usuarioId,
                "Usuario de teste",
                "ADMIN",
                true
        );

        return usuarioId;
    }

    private Long criarImovel(UUID familiaId) {

        Long imovelId = jdbcTemplate.queryForObject(
                """
                INSERT INTO public.imovel (
                    descricao,
                    valor_imovel
                )
                VALUES (?, ?)
                RETURNING id
                """,
                Long.class,
                "Imovel de teste",
                new BigDecimal("100000.00")
        );

        assertNotNull(imovelId);

        jdbcTemplate.update(
                """
                INSERT INTO financas.fin_imovel_familia (
                    familia_id,
                    imovel_id
                )
                VALUES (?, ?)
                """,
                familiaId,
                imovelId
        );

        return imovelId;
    }

    private UUID criarManutencao(UUID familiaId) {

        UUID id = UUID.randomUUID();

        UUID usuarioId = criarMembro(familiaId);

        Long imovelId = criarImovel(familiaId);

        jdbcTemplate.update(
                """
                INSERT INTO financas.fin_manutencao (
                    id,
                    familia_id,
                    imovel_id,
                    autor_usuario_id,
                    titulo,
                    tipo,
                    prioridade,
                    status
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """,
                id,
                familiaId,
                imovelId,
                usuarioId,
                "Manutencao de teste",
                "REFORMA",
                "ALTA",
                "EM_COTACAO"
        );

        return id;
    }

    private UUID criarFornecedor(UUID familiaId) {

        UUID id = UUID.randomUUID();

        jdbcTemplate.update(
                """
                INSERT INTO financas.fin_fornecedor (
                    id,
                    familia_id,
                    nome
                )
                VALUES (?, ?, ?)
                """,
                id,
                familiaId,
                "Fornecedor " + id
        );

        return id;
    }

    private UUID criarCotacao(
            UUID familiaId,
            UUID manutencaoId,
            UUID fornecedorId,
            boolean selecionada) {

        UUID id = UUID.randomUUID();

        jdbcTemplate.update(
                """
                INSERT INTO financas.fin_cotacao (
                    id,
                    familia_id,
                    manutencao_id,
                    fornecedor_id,
                    data_cotacao,
                    valor_total,
                    selecionada
                )
                VALUES (?, ?, ?, ?, CURRENT_DATE, ?, ?)
                """,
                id,
                familiaId,
                manutencaoId,
                fornecedorId,
                new BigDecimal("100.00"),
                selecionada
        );

        jdbcTemplate.update(
                """
                INSERT INTO financas.fin_cotacao_item (
                    id,
                    familia_id,
                    cotacao_id,
                    descricao,
                    unidade,
                    quantidade,
                    valor_unitario
                )
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """,
                UUID.randomUUID(),
                familiaId,
                id,
                "Material de teste",
                "UN",
                new BigDecimal("1.000"),
                new BigDecimal("100.00")
        );

        return id;
    }
}