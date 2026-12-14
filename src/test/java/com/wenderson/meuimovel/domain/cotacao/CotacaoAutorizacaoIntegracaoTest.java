package com.wenderson.meuimovel.domain.cotacao;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class CotacaoAutorizacaoIntegracaoTest {

    @Autowired
    private CotacaoService service;

    @Autowired
    private CotacaoRepository repository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    private UUID familiaA;
    private UUID familiaB;

    private UUID usuarioA;
    private UUID usuarioB;
    private UUID usuarioInativo;

    private UUID manutencaoA;
    private UUID manutencaoB;

    private UUID cotacaoA;
    private UUID cotacaoB;

    // ==========================================
    // PREPARACAO DOS TESTES
    // ==========================================

    @BeforeEach
    void prepararCenario() {

        String banco = jdbcTemplate.queryForObject(
                "SELECT current_database()",
                String.class
        );

        assertEquals(
                "meu_imovel_test",
                banco,
                "Os testes devem executar exclusivamente no banco de testes."
        );

        familiaA = UUID.randomUUID();
        familiaB = UUID.randomUUID();

        usuarioA = UUID.randomUUID();
        usuarioB = UUID.randomUUID();
        usuarioInativo = UUID.randomUUID();

        criarFamilia(familiaA, "Familia A");
        criarFamilia(familiaB, "Familia B");

        criarMembro(familiaA, usuarioA, true);
        criarMembro(familiaB, usuarioB, true);

        criarMembro(familiaA, usuarioInativo, false);

        manutencaoA = criarManutencao(familiaA, usuarioA);
        manutencaoB = criarManutencao(familiaB, usuarioB);

        UUID fornecedorA = criarFornecedor(familiaA);
        UUID fornecedorB = criarFornecedor(familiaB);

        cotacaoA = criarCotacao(
                familiaA,
                manutencaoA,
                fornecedorA
        );

        cotacaoB = criarCotacao(
                familiaB,
                manutencaoB,
                fornecedorB
        );

        entityManager.clear();
    }

    // ==========================================
    // 01 - CONSULTA AUTORIZADA
    // ==========================================

    @Test
    void devePermitirConsultaDaPropriaFamilia() {

        var resposta = service.buscar(
                familiaA,
                usuarioA,
                manutencaoA,
                cotacaoA
        );

        assertNotNull(resposta);

        assertEquals(cotacaoA, resposta.id());
        assertEquals(familiaA, resposta.familiaId());
        assertEquals(manutencaoA, resposta.manutencaoId());

        assertFalse(resposta.selecionada());
    }

    // ==========================================
    // 02 - SELECAO AUTORIZADA
    // ==========================================

    @Test
    void devePermitirSelecaoDaPropriaFamilia() {

        var resposta = service.selecionar(
                familiaA,
                usuarioA,
                manutencaoA,
                cotacaoA
        );

        assertTrue(resposta.selecionada());

        entityManager.flush();
        entityManager.clear();

        var cotacao = repository
                .findByIdAndFamiliaId(cotacaoA, familiaA)
                .orElseThrow();

        assertTrue(cotacao.isSelecionada());
    }

    // ==========================================
    // 03 - CONSULTA DE OUTRA FAMILIA
    // ==========================================

    @Test
    void deveNegarConsultaDeOutraFamilia() {

        var excecao = assertThrows(
                AccessDeniedException.class,
                () -> service.buscar(
                        familiaB,
                        usuarioA,
                        manutencaoB,
                        cotacaoB
                )
        );

        assertEquals(
                "Usuario sem permissao para acessar esta familia",
                excecao.getMessage()
        );
    }

    // ==========================================
    // 04 - SELECAO DE OUTRA FAMILIA
    // ==========================================

    @Test
    void deveNegarSelecaoDeOutraFamilia() {

        var excecao = assertThrows(
                AccessDeniedException.class,
                () -> service.selecionar(
                        familiaB,
                        usuarioA,
                        manutencaoB,
                        cotacaoB
                )
        );

        assertEquals(
                "Usuario sem permissao para acessar esta familia",
                excecao.getMessage()
        );
    }

    // ==========================================
    // 05 - MEMBRO INATIVO
    // ==========================================

    @Test
    void deveNegarAcessoDeMembroInativo() {

        var excecao = assertThrows(
                AccessDeniedException.class,
                () -> service.buscar(
                        familiaA,
                        usuarioInativo,
                        manutencaoA,
                        cotacaoA
                )
        );

        assertEquals(
                "Usuario sem permissao para acessar esta familia",
                excecao.getMessage()
        );
    }

    // ==========================================
    // 06 - ID DE COTACAO DE OUTRA FAMILIA
    // ==========================================

    @Test
    void deveImpedirAcessoComIdDeCotacaoDeOutraFamilia() {

        var excecao = assertThrows(
                ResponseStatusException.class,
                () -> service.buscar(
                        familiaA,
                        usuarioA,
                        manutencaoA,
                        cotacaoB
                )
        );

        assertEquals(
                HttpStatus.NOT_FOUND,
                excecao.getStatusCode()
        );

        assertEquals(
                "Cotação não encontrada.",
                excecao.getReason()
        );
    }

    // ==========================================
    // 07 - PRESERVAR DADOS APOS ACESSO NEGADO
    // ==========================================

    @Test
    void devePreservarCotacaoAposTentativaNaoAutorizada() {

        Boolean selecionadaAntes = jdbcTemplate.queryForObject(
                """
                SELECT selecionada
                FROM financas.fin_cotacao
                WHERE id = ? AND familia_id = ?
                """,
                Boolean.class,
                cotacaoB,
                familiaB
        );

        assertEquals(Boolean.FALSE, selecionadaAntes);

        assertThrows(
                AccessDeniedException.class,
                () -> service.selecionar(
                        familiaB,
                        usuarioA,
                        manutencaoB,
                        cotacaoB
                )
        );

        entityManager.flush();
        entityManager.clear();

        Boolean selecionadaDepois = jdbcTemplate.queryForObject(
                """
                SELECT selecionada
                FROM financas.fin_cotacao
                WHERE id = ? AND familia_id = ?
                """,
                Boolean.class,
                cotacaoB,
                familiaB
        );

        assertEquals(
                selecionadaAntes,
                selecionadaDepois
        );
    }

    // ==========================================
    // METODOS AUXILIARES
    // ==========================================

    private void criarFamilia(UUID familiaId, String nome) {

        jdbcTemplate.update(
                """
                INSERT INTO financas.fin_familia (
                    id,
                    nome
                )
                VALUES (?, ?)
                """,
                familiaId,
                nome
        );
    }

    private void criarMembro(
            UUID familiaId,
            UUID usuarioId,
            boolean ativo
    ) {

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
                "MEMBRO",
                ativo
        );
    }

    private UUID criarManutencao(
            UUID familiaId,
            UUID usuarioId
    ) {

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
                "Imovel de teste de autorizacao",
                new BigDecimal("100000.00")
        );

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

        UUID manutencaoId = UUID.randomUUID();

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
                manutencaoId,
                familiaId,
                imovelId,
                usuarioId,
                "Manutencao de teste",
                "REFORMA",
                "ALTA",
                "EM_COTACAO"
        );

        return manutencaoId;
    }

    private UUID criarFornecedor(UUID familiaId) {

        UUID fornecedorId = UUID.randomUUID();

        jdbcTemplate.update(
                """
                INSERT INTO financas.fin_fornecedor (
                    id,
                    familia_id,
                    nome
                )
                VALUES (?, ?, ?)
                """,
                fornecedorId,
                familiaId,
                "Fornecedor " + fornecedorId
        );

        return fornecedorId;
    }

    private UUID criarCotacao(
            UUID familiaId,
            UUID manutencaoId,
            UUID fornecedorId
    ) {

        UUID cotacaoId = UUID.randomUUID();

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
                cotacaoId,
                familiaId,
                manutencaoId,
                fornecedorId,
                new BigDecimal("100.00"),
                false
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
                cotacaoId,
                "Material de teste",
                "UN",
                new BigDecimal("1.000"),
                new BigDecimal("100.00")
        );

        return cotacaoId;
    }
}