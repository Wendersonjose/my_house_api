package com.wenderson.meuimovel.domain.cotacao;

import com.wenderson.meuimovel.domain.financas.AutorizacaoFamiliaService;
import com.wenderson.meuimovel.domain.manutencao.Manutencao;
import com.wenderson.meuimovel.domain.manutencao.ManutencaoRepository;
import com.wenderson.meuimovel.domain.manutencao.StatusManutencao;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CotacaoServiceTest {

    @Mock
    private CotacaoRepository repository;

    @Mock
    private CotacaoItemRepository itemRepository;

    @Mock
    private FornecedorRepository fornecedorRepository;

    @Mock
    private ManutencaoRepository manutencaoRepository;

    @Mock
    private AutorizacaoFamiliaService autorizacao;

    private CotacaoService service;

    private UUID familiaId;
    private UUID usuarioId;
    private UUID manutencaoId;
    private UUID cotacaoId;

    @BeforeEach
    void configurar() {

        familiaId = UUID.randomUUID();
        usuarioId = UUID.randomUUID();
        manutencaoId = UUID.randomUUID();
        cotacaoId = UUID.randomUUID();

        service = new CotacaoService(
                repository,
                itemRepository,
                fornecedorRepository,
                manutencaoRepository,
                autorizacao
        );
    }

    // ==========================================
    // 01 - AUTORIZACAO
    // ==========================================

    @Test
    void deveImpedirSelecaoQuandoUsuarioNaoPertenceAFamilia() {

        doThrow(new AccessDeniedException("Acesso negado"))
                .when(autorizacao)
                .verificarAcesso(familiaId, usuarioId);

        assertThrows(
                AccessDeniedException.class,
                () -> service.selecionar(
                        familiaId,
                        usuarioId,
                        manutencaoId,
                        cotacaoId
                )
        );

        verify(autorizacao)
                .verificarAcesso(familiaId, usuarioId);

        verifyNoInteractions(
                repository,
                itemRepository,
                fornecedorRepository,
                manutencaoRepository
        );
    }

    // ==========================================
    // 02 - MANUTENCAO CONCLUIDA
    // ==========================================

    @Test
    void deveImpedirSelecaoQuandoManutencaoEstiverConcluida() {

        simularManutencao(StatusManutencao.CONCLUIDA);

        var exception = assertThrows(
                ResponseStatusException.class,
                () -> service.selecionar(
                        familiaId,
                        usuarioId,
                        manutencaoId,
                        cotacaoId
                )
        );

        assertEquals(
                HttpStatus.CONFLICT,
                exception.getStatusCode()
        );

        assertEquals(
                "Não é permitido alterar cotações de uma manutenção finalizada.",
                exception.getReason()
        );

        verify(autorizacao)
                .verificarAcesso(familiaId, usuarioId);

        verifyNoInteractions(
                repository,
                itemRepository,
                fornecedorRepository
        );
    }

    // ==========================================
    // 03 - MANUTENCAO CANCELADA
    // ==========================================

    @Test
    void deveImpedirSelecaoQuandoManutencaoEstiverCancelada() {

        simularManutencao(StatusManutencao.CANCELADA);

        var exception = assertThrows(
                ResponseStatusException.class,
                () -> service.selecionar(
                        familiaId,
                        usuarioId,
                        manutencaoId,
                        cotacaoId
                )
        );

        assertEquals(
                HttpStatus.CONFLICT,
                exception.getStatusCode()
        );

        assertEquals(
                "Não é permitido alterar cotações de uma manutenção finalizada.",
                exception.getReason()
        );

        verifyNoInteractions(
                repository,
                itemRepository,
                fornecedorRepository
        );
    }

    // ==========================================
    // 04 - COTACAO SEM ITENS
    // ==========================================

    @Test
    void deveImpedirSelecaoDeCotacaoSemItens() {

        simularManutencao(StatusManutencao.EM_COTACAO);

        Cotacao cotacao = mock(Cotacao.class);

        when(cotacao.getManutencaoId())
                .thenReturn(manutencaoId);

        when(repository.buscarParaAtualizacao(
                cotacaoId,
                familiaId
        )).thenReturn(Optional.of(cotacao));

        when(itemRepository.existsByFamiliaIdAndCotacaoId(
                familiaId,
                cotacaoId
        )).thenReturn(false);

        var exception = assertThrows(
                ResponseStatusException.class,
                () -> service.selecionar(
                        familiaId,
                        usuarioId,
                        manutencaoId,
                        cotacaoId
                )
        );

        assertEquals(
                HttpStatus.CONFLICT,
                exception.getStatusCode()
        );

        assertEquals(
                "Não é permitido selecionar uma cotação sem itens.",
                exception.getReason()
        );

        verify(cotacao, never()).selecionar();

        verify(repository, never()).flush();

        verifyNoInteractions(fornecedorRepository);
    }

    // ==========================================
    // 05 - COTACAO DE OUTRA MANUTENCAO
    // ==========================================

    @Test
    void deveImpedirSelecaoDeCotacaoDeOutraManutencao() {

        simularManutencao(StatusManutencao.EM_COTACAO);

        UUID outraManutencaoId = UUID.randomUUID();

        Cotacao cotacao = mock(Cotacao.class);

        when(cotacao.getManutencaoId())
                .thenReturn(outraManutencaoId);

        when(repository.buscarParaAtualizacao(
                cotacaoId,
                familiaId
        )).thenReturn(Optional.of(cotacao));

        var exception = assertThrows(
                ResponseStatusException.class,
                () -> service.selecionar(
                        familiaId,
                        usuarioId,
                        manutencaoId,
                        cotacaoId
                )
        );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );

        assertEquals(
                "Cotação não encontrada.",
                exception.getReason()
        );

        verify(cotacao, never()).selecionar();

        verify(repository, never()).flush();

        verifyNoInteractions(
                itemRepository,
                fornecedorRepository
        );
    }

    // ==========================================
    // 06 - SELECAO MULTIPLA
    // ==========================================

    @Test
    void devePermitirMultiplasCotacoesSelecionadas() {

        simularManutencao(StatusManutencao.EM_COTACAO);

        UUID primeiraCotacaoId = cotacaoId;
        UUID segundaCotacaoId = UUID.randomUUID();

        Cotacao primeiraCotacao =
                simularCotacaoParaDetalhamento(
                        primeiraCotacaoId,
                        false
                );

        Cotacao segundaCotacao =
                simularCotacaoParaDetalhamento(
                        segundaCotacaoId,
                        false
                );

        when(itemRepository.existsByFamiliaIdAndCotacaoId(
                familiaId,
                primeiraCotacaoId
        )).thenReturn(true);

        when(itemRepository.existsByFamiliaIdAndCotacaoId(
                familiaId,
                segundaCotacaoId
        )).thenReturn(true);

        service.selecionar(
                familiaId,
                usuarioId,
                manutencaoId,
                primeiraCotacaoId
        );

        service.selecionar(
                familiaId,
                usuarioId,
                manutencaoId,
                segundaCotacaoId
        );

        assertTrue(primeiraCotacao.isSelecionada());
        assertTrue(segundaCotacao.isSelecionada());

        verify(primeiraCotacao, times(1)).selecionar();

        verify(segundaCotacao, times(1)).selecionar();

        verify(primeiraCotacao, never()).desmarcarSelecao();

        verify(segundaCotacao, never()).desmarcarSelecao();

        verify(repository, times(2)).flush();
    }

    // ==========================================
    // 07 - DESMARCACAO INDEPENDENTE
    // ==========================================

    @Test
    void deveDesmarcarCotacaoSemAlterarAsDemais() {

        simularManutencao(StatusManutencao.EM_COTACAO);

        Cotacao cotacao = simularCotacaoParaDetalhamento(
                cotacaoId,
                true
        );

        Cotacao outraCotacao = mock(Cotacao.class);

        when(outraCotacao.isSelecionada())
                .thenReturn(true);

        service.desmarcarSelecao(
                familiaId,
                usuarioId,
                manutencaoId,
                cotacaoId
        );

        assertFalse(cotacao.isSelecionada());

        assertTrue(outraCotacao.isSelecionada());

        verify(cotacao, times(1)).desmarcarSelecao();

        verify(outraCotacao, never()).desmarcarSelecao();

        verify(repository)
                .buscarParaAtualizacao(cotacaoId, familiaId);

        verify(repository).flush();

        verifyNoMoreInteractions(repository);
    }

    // ==========================================
    // 08 - IDEMPOTENCIA DA SELECAO
    // ==========================================

    @Test
    void deveManterSelecaoIdempotente() {

        simularManutencao(StatusManutencao.EM_COTACAO);

        Cotacao cotacao = simularCotacaoParaDetalhamento(
                cotacaoId,
                false
        );

        when(itemRepository.existsByFamiliaIdAndCotacaoId(
                familiaId,
                cotacaoId
        )).thenReturn(true);

        service.selecionar(
                familiaId,
                usuarioId,
                manutencaoId,
                cotacaoId
        );

        service.selecionar(
                familiaId,
                usuarioId,
                manutencaoId,
                cotacaoId
        );

        assertTrue(cotacao.isSelecionada());

        verify(cotacao, times(1)).selecionar();

        verify(cotacao, never()).desmarcarSelecao();

        verify(repository, times(1)).flush();
    }

    // ==========================================
    // 09 - IDEMPOTENCIA DA DESMARCACAO
    // ==========================================

    @Test
    void deveManterDesmarcacaoIdempotente() {

        simularManutencao(StatusManutencao.EM_COTACAO);

        Cotacao cotacao = simularCotacaoParaDetalhamento(
                cotacaoId,
                true
        );

        service.desmarcarSelecao(
                familiaId,
                usuarioId,
                manutencaoId,
                cotacaoId
        );

        service.desmarcarSelecao(
                familiaId,
                usuarioId,
                manutencaoId,
                cotacaoId
        );

        assertFalse(cotacao.isSelecionada());

        verify(cotacao, times(1)).desmarcarSelecao();

        verify(cotacao, never()).selecionar();

        verify(repository, times(1)).flush();
    }

    // ==========================================
    // 10 - PROTECAO DO ULTIMO ITEM
    // ==========================================

    @Test
    void deveImpedirExclusaoDoUltimoItemDeCotacaoSelecionada() {

        simularManutencao(StatusManutencao.EM_COTACAO);

        UUID itemId = UUID.randomUUID();

        Cotacao cotacao = mock(Cotacao.class);

        CotacaoItem item = mock(CotacaoItem.class);

        when(cotacao.getManutencaoId())
                .thenReturn(manutencaoId);

        when(cotacao.isSelecionada())
                .thenReturn(true);

        when(repository.buscarParaAtualizacao(
                cotacaoId,
                familiaId
        )).thenReturn(Optional.of(cotacao));

        when(itemRepository.findByIdAndFamiliaIdAndCotacaoId(
                itemId,
                familiaId,
                cotacaoId
        )).thenReturn(Optional.of(item));

        when(itemRepository.findAllByFamiliaIdAndCotacaoId(
                familiaId,
                cotacaoId
        )).thenReturn(List.of(item));

        var exception = assertThrows(
                ResponseStatusException.class,
                () -> service.excluirItem(
                        familiaId,
                        usuarioId,
                        manutencaoId,
                        cotacaoId,
                        itemId
                )
        );

        assertEquals(
                HttpStatus.CONFLICT,
                exception.getStatusCode()
        );

        assertEquals(
                "Não é permitido excluir o último item de uma cotação selecionada.",
                exception.getReason()
        );

        verify(itemRepository, never()).delete(any(CotacaoItem.class));

        verify(itemRepository, never()).flush();

        verify(repository, never()).flush();

        verifyNoInteractions(fornecedorRepository);
    }

    // ==========================================
    // METODOS AUXILIARES
    // ==========================================

    private void simularManutencao(
            StatusManutencao status) {

        Manutencao manutencao = mock(Manutencao.class);

        when(manutencao.getStatus())
                .thenReturn(status);

        when(manutencaoRepository.buscarParaAtualizacao(
                manutencaoId,
                familiaId
        )).thenReturn(Optional.of(manutencao));
    }

    private Cotacao simularCotacaoParaDetalhamento(
            UUID id,
            boolean selecionada) {

        UUID fornecedorId = UUID.randomUUID();

        Cotacao cotacao = mock(Cotacao.class);

        Fornecedor fornecedor = mock(Fornecedor.class);

        AtomicBoolean estadoSelecao =
                new AtomicBoolean(selecionada);

        when(cotacao.getId())
                .thenReturn(id);

        when(cotacao.getFamiliaId())
                .thenReturn(familiaId);

        when(cotacao.getManutencaoId())
                .thenReturn(manutencaoId);

        when(cotacao.getFornecedorId())
                .thenReturn(fornecedorId);

        when(cotacao.isSelecionada())
                .thenAnswer(invocation -> estadoSelecao.get());

        lenient().doAnswer(invocation -> {

            estadoSelecao.set(true);

            return null;

        }).when(cotacao).selecionar();

        lenient().doAnswer(invocation -> {

            estadoSelecao.set(false);

            return null;

        }).when(cotacao).desmarcarSelecao();

        when(repository.buscarParaAtualizacao(
                id,
                familiaId
        )).thenReturn(Optional.of(cotacao));

        when(fornecedor.getNome())
                .thenReturn("Fornecedor de teste");

        when(fornecedorRepository.findByIdAndFamiliaId(
                fornecedorId,
                familiaId
        )).thenReturn(Optional.of(fornecedor));

        when(itemRepository.findAllByFamiliaIdAndCotacaoId(
                familiaId,
                id
        )).thenReturn(List.of());

        return cotacao;
    }
}