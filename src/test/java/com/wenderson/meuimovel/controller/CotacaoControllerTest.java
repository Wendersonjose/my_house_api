package com.wenderson.meuimovel.controller;

import com.wenderson.meuimovel.domain.cotacao.*;
import com.wenderson.meuimovel.infra.security.SecurityConfig;
import com.wenderson.meuimovel.infra.security.UsuarioAutenticado;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import static org.springframework.security.test.web.servlet
        .request.SecurityMockMvcRequestPostProcessors.jwt;

import static org.springframework.test.web.servlet
        .request.MockMvcRequestBuilders.*;

import static org.springframework.test.web.servlet
        .result.MockMvcResultMatchers.*;

@WebMvcTest(
        controllers = CotacaoController.class,
        properties = {
                "spring.security.oauth2.resourceserver.jwt.issuer-uri=https://supabase.invalid/auth/v1",
                "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=https://supabase.invalid/auth/v1/.well-known/jwks.json"
        }
)
@Import({
        SecurityConfig.class,
        UsuarioAutenticado.class
})
class CotacaoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CotacaoService service;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    private static final String URL_BASE =
            "/familias/{familiaId}/manutencoes/{manutencaoId}/cotacoes";

    private final UUID familiaId = UUID.randomUUID();
    private final UUID usuarioId = UUID.randomUUID();
    private final UUID manutencaoId = UUID.randomUUID();
    private final UUID cotacaoId = UUID.randomUUID();
    private final UUID fornecedorId = UUID.randomUUID();
    private final UUID itemId = UUID.randomUUID();

    // ==========================================
    // 01 - CADASTRAR COTACAO
    // ==========================================

    @Test
    void deveCadastrarCotacaoComUsuarioAutenticado()
            throws Exception {

        var resposta = criarResposta(false);

        when(service.cadastrar(
                eq(familiaId),
                eq(usuarioId),
                eq(manutencaoId),
                any(DadosCadastroCotacao.class)
        )).thenReturn(resposta);

        mockMvc.perform(
                        post(URL_BASE, familiaId, manutencaoId)
                                .with(jwt().jwt(token -> token
                                        .subject(usuarioId.toString())))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(jsonCadastroCotacao())
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id")
                        .value(cotacaoId.toString()))
                .andExpect(jsonPath("$.familiaId")
                        .value(familiaId.toString()))
                .andExpect(jsonPath("$.manutencaoId")
                        .value(manutencaoId.toString()))
                .andExpect(jsonPath("$.selecionada")
                        .value(false));

        verify(service).cadastrar(
                eq(familiaId),
                eq(usuarioId),
                eq(manutencaoId),
                any(DadosCadastroCotacao.class)
        );
    }

    // ==========================================
    // 02 - LISTAR COTACOES
    // ==========================================

    @Test
    void deveListarCotacoesComUsuarioAutenticado()
            throws Exception {

        Cotacao cotacao = criarEntidade(false);

        var resposta = new DadosListagemCotacao(
                cotacao,
                "Fornecedor de teste"
        );

        when(service.listar(
                familiaId,
                usuarioId,
                manutencaoId
        )).thenReturn(List.of(resposta));

        mockMvc.perform(
                        get(URL_BASE, familiaId, manutencaoId)
                                .with(jwt().jwt(token -> token
                                        .subject(usuarioId.toString())))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id")
                        .value(cotacaoId.toString()))
                .andExpect(jsonPath("$[0].selecionada")
                        .value(false));

        verify(service).listar(
                familiaId,
                usuarioId,
                manutencaoId
        );
    }

    // ==========================================
    // 03 - BUSCAR COTACAO
    // ==========================================

    @Test
    void deveBuscarCotacaoPorId()
            throws Exception {

        var resposta = criarResposta(false);

        when(service.buscar(
                familiaId,
                usuarioId,
                manutencaoId,
                cotacaoId
        )).thenReturn(resposta);

        mockMvc.perform(
                        get(
                                URL_BASE + "/{cotacaoId}",
                                familiaId,
                                manutencaoId,
                                cotacaoId
                        )
                                .with(jwt().jwt(token -> token
                                        .subject(usuarioId.toString())))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(cotacaoId.toString()))
                .andExpect(jsonPath("$.nomeFornecedor")
                        .value("Fornecedor de teste"));

        verify(service).buscar(
                familiaId,
                usuarioId,
                manutencaoId,
                cotacaoId
        );
    }

    // ==========================================
    // 04 - ATUALIZAR COTACAO
    // ==========================================

    @Test
    void deveAtualizarCotacao()
            throws Exception {

        var resposta = criarResposta(false);

        when(service.atualizar(
                eq(familiaId),
                eq(usuarioId),
                eq(manutencaoId),
                eq(cotacaoId),
                any(DadosAtualizacaoCotacao.class)
        )).thenReturn(resposta);

        String json = """
                {
                    "numeroOrcamento": "ORC-002",
                    "dataCotacao": "2026-12-03",
                    "observacao": "Orcamento atualizado"
                }
                """;

        mockMvc.perform(
                        put(
                                URL_BASE + "/{cotacaoId}",
                                familiaId,
                                manutencaoId,
                                cotacaoId
                        )
                                .with(jwt().jwt(token -> token
                                        .subject(usuarioId.toString())))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(cotacaoId.toString()));

        verify(service).atualizar(
                eq(familiaId),
                eq(usuarioId),
                eq(manutencaoId),
                eq(cotacaoId),
                any(DadosAtualizacaoCotacao.class)
        );
    }

    // ==========================================
    // 05 - ADICIONAR ITEM
    // ==========================================

    @Test
    void deveAdicionarItemNaCotacao()
            throws Exception {

        var resposta = criarResposta(false);

        when(service.adicionarItem(
                eq(familiaId),
                eq(usuarioId),
                eq(manutencaoId),
                eq(cotacaoId),
                any(DadosCadastroCotacaoItem.class)
        )).thenReturn(resposta);

        mockMvc.perform(
                        post(
                                URL_BASE + "/{cotacaoId}/itens",
                                familiaId,
                                manutencaoId,
                                cotacaoId
                        )
                                .with(jwt().jwt(token -> token
                                        .subject(usuarioId.toString())))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(jsonItem())
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id")
                        .value(cotacaoId.toString()));

        verify(service).adicionarItem(
                eq(familiaId),
                eq(usuarioId),
                eq(manutencaoId),
                eq(cotacaoId),
                any(DadosCadastroCotacaoItem.class)
        );
    }

    // ==========================================
    // 06 - ATUALIZAR ITEM
    // ==========================================

    @Test
    void deveAtualizarItemDaCotacao()
            throws Exception {

        var resposta = criarResposta(false);

        when(service.atualizarItem(
                eq(familiaId),
                eq(usuarioId),
                eq(manutencaoId),
                eq(cotacaoId),
                eq(itemId),
                any(DadosAtualizacaoCotacaoItem.class)
        )).thenReturn(resposta);

        mockMvc.perform(
                        put(
                                URL_BASE + "/{cotacaoId}/itens/{itemId}",
                                familiaId,
                                manutencaoId,
                                cotacaoId,
                                itemId
                        )
                                .with(jwt().jwt(token -> token
                                        .subject(usuarioId.toString())))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(jsonItem())
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(cotacaoId.toString()));

        verify(service).atualizarItem(
                eq(familiaId),
                eq(usuarioId),
                eq(manutencaoId),
                eq(cotacaoId),
                eq(itemId),
                any(DadosAtualizacaoCotacaoItem.class)
        );
    }

    // ==========================================
    // 07 - EXCLUIR ITEM
    // ==========================================

    @Test
    void deveExcluirItemDaCotacao()
            throws Exception {

        var resposta = criarResposta(false);

        when(service.excluirItem(
                familiaId,
                usuarioId,
                manutencaoId,
                cotacaoId,
                itemId
        )).thenReturn(resposta);

        mockMvc.perform(
                        delete(
                                URL_BASE + "/{cotacaoId}/itens/{itemId}",
                                familiaId,
                                manutencaoId,
                                cotacaoId,
                                itemId
                        )
                                .with(jwt().jwt(token -> token
                                        .subject(usuarioId.toString())))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(cotacaoId.toString()));

        verify(service).excluirItem(
                familiaId,
                usuarioId,
                manutencaoId,
                cotacaoId,
                itemId
        );
    }

    // ==========================================
    // 08 - SELECIONAR COTACAO
    // ==========================================

    @Test
    void deveSelecionarCotacao()
            throws Exception {

        var resposta = criarResposta(true);

        when(service.selecionar(
                familiaId,
                usuarioId,
                manutencaoId,
                cotacaoId
        )).thenReturn(resposta);

        mockMvc.perform(
                        put(
                                URL_BASE + "/{cotacaoId}/selecionar",
                                familiaId,
                                manutencaoId,
                                cotacaoId
                        )
                                .with(jwt().jwt(token -> token
                                        .subject(usuarioId.toString())))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.selecionada")
                        .value(true));

        verify(service).selecionar(
                familiaId,
                usuarioId,
                manutencaoId,
                cotacaoId
        );
    }

    // ==========================================
    // 09 - DESMARCAR COTACAO
    // ==========================================

    @Test
    void deveDesmarcarCotacao()
            throws Exception {

        var resposta = criarResposta(false);

        when(service.desmarcarSelecao(
                familiaId,
                usuarioId,
                manutencaoId,
                cotacaoId
        )).thenReturn(resposta);

        mockMvc.perform(
                        put(
                                URL_BASE + "/{cotacaoId}/desmarcar",
                                familiaId,
                                manutencaoId,
                                cotacaoId
                        )
                                .with(jwt().jwt(token -> token
                                        .subject(usuarioId.toString())))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.selecionada")
                        .value(false));

        verify(service).desmarcarSelecao(
                familiaId,
                usuarioId,
                manutencaoId,
                cotacaoId
        );
    }

    // ==========================================
    // 10 - SEM AUTENTICACAO
    // ==========================================

    @Test
    void deveNegarRequisicaoSemAutenticacao()
            throws Exception {

        mockMvc.perform(
                        put(
                                URL_BASE + "/{cotacaoId}/selecionar",
                                familiaId,
                                manutencaoId,
                                cotacaoId
                        )
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(service);
    }

    // ==========================================
    // 11 - SEM AUTORIZACAO
    // ==========================================

    @Test
    void deveNegarUsuarioSemAcessoAFamilia()
            throws Exception {

        when(service.selecionar(
                familiaId,
                usuarioId,
                manutencaoId,
                cotacaoId
        )).thenThrow(
                new AccessDeniedException("Acesso negado")
        );

        mockMvc.perform(
                        put(
                                URL_BASE + "/{cotacaoId}/selecionar",
                                familiaId,
                                manutencaoId,
                                cotacaoId
                        )
                                .with(jwt().jwt(token -> token
                                        .subject(usuarioId.toString())))
                )
                .andExpect(status().isForbidden());

        verify(service).selecionar(
                familiaId,
                usuarioId,
                manutencaoId,
                cotacaoId
        );
    }

    // ==========================================
    // 12 - COTACAO NAO ENCONTRADA
    // ==========================================

    @Test
    void deveRetornar404QuandoCotacaoNaoExistir()
            throws Exception {

        when(service.buscar(
                familiaId,
                usuarioId,
                manutencaoId,
                cotacaoId
        )).thenThrow(
                new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Cotação não encontrada."
                )
        );

        mockMvc.perform(
                        get(
                                URL_BASE + "/{cotacaoId}",
                                familiaId,
                                manutencaoId,
                                cotacaoId
                        )
                                .with(jwt().jwt(token -> token
                                        .subject(usuarioId.toString())))
                )
                .andExpect(status().isNotFound());

        verify(service).buscar(
                familiaId,
                usuarioId,
                manutencaoId,
                cotacaoId
        );
    }

    // ==========================================
    // 13 - CONFLITO NA SELECAO
    // ==========================================

    @Test
    void deveRetornar409AoSelecionarCotacaoSemItens()
            throws Exception {

        when(service.selecionar(
                familiaId,
                usuarioId,
                manutencaoId,
                cotacaoId
        )).thenThrow(
                new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Não é permitido selecionar uma cotação sem itens."
                )
        );

        mockMvc.perform(
                        put(
                                URL_BASE + "/{cotacaoId}/selecionar",
                                familiaId,
                                manutencaoId,
                                cotacaoId
                        )
                                .with(jwt().jwt(token -> token
                                        .subject(usuarioId.toString())))
                )
                .andExpect(status().isConflict());

        verify(service).selecionar(
                familiaId,
                usuarioId,
                manutencaoId,
                cotacaoId
        );
    }

    // ==========================================
    // 14 - CADASTRO INVALIDO
    // ==========================================

    @Test
    void deveRejeitarCadastroSemFornecedor()
            throws Exception {

        String json = """
                {
                    "dataCotacao": "2026-12-03",
                    "observacao": "Cotacao invalida"
                }
                """;

        mockMvc.perform(
                        post(URL_BASE, familiaId, manutencaoId)
                                .with(jwt().jwt(token -> token
                                        .subject(usuarioId.toString())))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json)
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    // ==========================================
    // 15 - QUANTIDADE INVALIDA
    // ==========================================

    @Test
    void deveRejeitarItemComQuantidadeInvalida()
            throws Exception {

        String json = """
                {
                    "descricao": "Telha",
                    "marca": "Marca teste",
                    "unidade": "UN",
                    "quantidade": -1,
                    "valorUnitario": 4.00
                }
                """;

        mockMvc.perform(
                        post(
                                URL_BASE + "/{cotacaoId}/itens",
                                familiaId,
                                manutencaoId,
                                cotacaoId
                        )
                                .with(jwt().jwt(token -> token
                                        .subject(usuarioId.toString())))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(json)
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    // ==========================================
    // METODOS AUXILIARES
    // ==========================================

    private Cotacao criarEntidade(boolean selecionada) {

        Cotacao cotacao = mock(Cotacao.class);

        when(cotacao.getId())
                .thenReturn(cotacaoId);

        when(cotacao.getFamiliaId())
                .thenReturn(familiaId);

        when(cotacao.getManutencaoId())
                .thenReturn(manutencaoId);

        when(cotacao.getFornecedorId())
                .thenReturn(fornecedorId);

        when(cotacao.getDataCotacao())
                .thenReturn(LocalDate.of(2026, 12, 3));

        when(cotacao.getValorTotal())
                .thenReturn(new BigDecimal("100.00"));

        when(cotacao.isSelecionada())
                .thenReturn(selecionada);

        return cotacao;
    }

    private DadosDetalhamentoCotacao criarResposta(
            boolean selecionada) {

        return new DadosDetalhamentoCotacao(
                criarEntidade(selecionada),
                "Fornecedor de teste",
                List.of()
        );
    }

    private String jsonCadastroCotacao() {

        return """
                {
                    "fornecedorId": "%s",
                    "numeroOrcamento": "ORC-001",
                    "dataCotacao": "2026-12-03",
                    "observacao": "Cotacao de teste"
                }
                """.formatted(fornecedorId);
    }

    private String jsonItem() {

        return """
                {
                    "descricao": "Telha",
                    "marca": "Marca teste",
                    "unidade": "UN",
                    "quantidade": 25,
                    "valorUnitario": 4.00
                }
                """;
    }
}