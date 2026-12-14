package com.wenderson.meuimovel.domain.cotacao;

import com.wenderson.meuimovel.domain.financas.AutorizacaoFamiliaService;
import com.wenderson.meuimovel.domain.manutencao.Manutencao;
import com.wenderson.meuimovel.domain.manutencao.ManutencaoRepository;
import com.wenderson.meuimovel.domain.manutencao.StatusManutencao;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class CotacaoService {

    private static final BigDecimal LIMITE_MONETARIO = new BigDecimal("999999999999.99");

    private final CotacaoRepository repository;
    private final CotacaoItemRepository itemRepository;
    private final FornecedorRepository fornecedorRepository;
    private final ManutencaoRepository manutencaoRepository;
    private final AutorizacaoFamiliaService autorizacao;

    // CONSTRUTOR

    public CotacaoService(CotacaoRepository repository, CotacaoItemRepository itemRepository, FornecedorRepository fornecedorRepository, ManutencaoRepository manutencaoRepository, AutorizacaoFamiliaService autorizacao) {
        this.repository = repository;
        this.itemRepository = itemRepository;
        this.fornecedorRepository = fornecedorRepository;
        this.manutencaoRepository = manutencaoRepository;
        this.autorizacao = autorizacao;
    }

    // CADASTRAR COTAÇÃO

    @Transactional
    public DadosDetalhamentoCotacao cadastrar(UUID familiaId, UUID usuarioId, UUID manutencaoId, DadosCadastroCotacao dados) {

        autorizacao.verificarAcesso(familiaId, usuarioId);

        validarManutencaoParaAlteracao(familiaId, manutencaoId);

        var fornecedor = localizarFornecedor(familiaId, dados.fornecedorId());

        var cotacao = new Cotacao(familiaId, manutencaoId, fornecedor.getId(), dados.numeroOrcamento(), dados.dataCotacao(), dados.observacao());

        repository.saveAndFlush(cotacao);

        return new DadosDetalhamentoCotacao(cotacao, fornecedor.getNome(), List.of());
    }

    // LISTAR COTAÇÕES

    @Transactional(readOnly = true)
    public List<DadosListagemCotacao> listar(UUID familiaId, UUID usuarioId, UUID manutencaoId) {

        autorizacao.verificarAcesso(familiaId, usuarioId);

        localizarManutencao(familiaId, manutencaoId);

        var cotacoes = repository.findAllByFamiliaIdAndManutencaoIdOrderByDataCotacaoDesc(familiaId, manutencaoId);

        if (cotacoes.isEmpty()) {
            return List.of();
        }

        var fornecedorIds = cotacoes.stream().map(Cotacao::getFornecedorId).distinct().toList();

        Map<UUID, String> nomesFornecedores = fornecedorRepository.findAllByFamiliaIdAndIdIn(familiaId, fornecedorIds).stream().collect(Collectors.toMap(Fornecedor::getId, Fornecedor::getNome));

        return cotacoes.stream().map(cotacao -> new DadosListagemCotacao(cotacao, nomesFornecedores.get(cotacao.getFornecedorId()))).toList();
    }

    // BUSCAR COTAÇÃO

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public DadosDetalhamentoCotacao buscar(UUID familiaId, UUID usuarioId, UUID manutencaoId, UUID cotacaoId) {

        autorizacao.verificarAcesso(familiaId, usuarioId);

        var cotacao = localizarCotacao(familiaId, manutencaoId, cotacaoId);

        return detalhar(cotacao);
    }

    // ATUALIZAR COTAÇÃO

    @Transactional
    public DadosDetalhamentoCotacao atualizar(UUID familiaId, UUID usuarioId, UUID manutencaoId, UUID cotacaoId, DadosAtualizacaoCotacao dados) {

        autorizacao.verificarAcesso(familiaId, usuarioId);

        validarManutencaoParaAlteracao(familiaId, manutencaoId);

        var cotacao = localizarCotacaoParaAtualizacao(familiaId, manutencaoId, cotacaoId);

        cotacao.atualizar(dados);

        repository.flush();

        return detalhar(cotacao);
    }

    // ADICIONAR ITEM À COTAÇÃO

    @Transactional
    public DadosDetalhamentoCotacao adicionarItem(UUID familiaId, UUID usuarioId, UUID manutencaoId, UUID cotacaoId, DadosCadastroCotacaoItem dados) {

        autorizacao.verificarAcesso(familiaId, usuarioId);

        validarManutencaoParaAlteracao(familiaId, manutencaoId);

        var cotacao = localizarCotacaoParaAtualizacao(familiaId, manutencaoId, cotacaoId);

        validarSubtotal(dados.quantidade(), dados.valorUnitario());

        var item = new CotacaoItem(familiaId, cotacaoId, dados.descricao(), dados.marca(), dados.unidade(), dados.quantidade(), dados.valorUnitario());

        itemRepository.saveAndFlush(item);

        recalcularValorTotal(cotacao);

        return detalhar(cotacao);
    }

    // ATUALIZAR ITEM DA COTAÇÃO

    @Transactional
    public DadosDetalhamentoCotacao atualizarItem(UUID familiaId, UUID usuarioId, UUID manutencaoId, UUID cotacaoId, UUID itemId, DadosAtualizacaoCotacaoItem dados) {

        autorizacao.verificarAcesso(familiaId, usuarioId);

        validarManutencaoParaAlteracao(familiaId, manutencaoId);

        var cotacao = localizarCotacaoParaAtualizacao(familiaId, manutencaoId, cotacaoId);

        var item = localizarItem(familiaId, cotacaoId, itemId);

        validarSubtotal(dados.quantidade(), dados.valorUnitario());

        item.atualizar(dados.descricao(), dados.marca(), dados.unidade(), dados.quantidade(), dados.valorUnitario());

        itemRepository.flush();

        recalcularValorTotal(cotacao);

        return detalhar(cotacao);
    }

    // EXCLUIR ITEM DA COTAÇÃO

    @Transactional
    public DadosDetalhamentoCotacao excluirItem(UUID familiaId, UUID usuarioId, UUID manutencaoId, UUID cotacaoId, UUID itemId) {

        autorizacao.verificarAcesso(familiaId, usuarioId);

        validarManutencaoParaAlteracao(familiaId, manutencaoId);

        var cotacao = localizarCotacaoParaAtualizacao(familiaId, manutencaoId, cotacaoId);

        var item = localizarItem(familiaId, cotacaoId, itemId);

        if (cotacao.isSelecionada() && itemRepository.findAllByFamiliaIdAndCotacaoId(familiaId, cotacaoId).size() == 1) {

            throw new ResponseStatusException(HttpStatus.CONFLICT, "Não é permitido excluir o último item de uma cotação selecionada.");
        }

        itemRepository.delete(item);

        itemRepository.flush();

        recalcularValorTotal(cotacao);

        return detalhar(cotacao);
    }


    // SELECIONAR COTAÇÃO

    @Transactional
    public DadosDetalhamentoCotacao selecionar(
            UUID familiaId,
            UUID usuarioId,
            UUID manutencaoId,
            UUID cotacaoId
    ) {

        autorizacao.verificarAcesso(familiaId, usuarioId);

        validarManutencaoParaAlteracao(familiaId, manutencaoId);

        var cotacao = localizarCotacaoParaAtualizacao(
                familiaId,
                manutencaoId,
                cotacaoId
        );

        if (!itemRepository.existsByFamiliaIdAndCotacaoId(
                familiaId,
                cotacaoId
        )) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Não é permitido selecionar uma cotação sem itens."
            );
        }

        if (cotacao.isSelecionada()) {
            return detalhar(cotacao);
        }

        cotacao.selecionar();

        repository.flush();

        return detalhar(cotacao);
    }


    // DESMARCAR SELEÇÃO DA COTAÇÃO

    @Transactional
    public DadosDetalhamentoCotacao desmarcarSelecao(UUID familiaId, UUID usuarioId, UUID manutencaoId, UUID cotacaoId) {

        autorizacao.verificarAcesso(familiaId, usuarioId);

        validarManutencaoParaAlteracao(familiaId, manutencaoId);

        var cotacao = localizarCotacaoParaAtualizacao(familiaId, manutencaoId, cotacaoId);

        if (!cotacao.isSelecionada()) {
            return detalhar(cotacao);
        }

        cotacao.desmarcarSelecao();

        repository.flush();

        return detalhar(cotacao);
    }


    // ==========================================
    // MÉTODOS PRIVADOS AUXILIARES
    // ==========================================

    // LOCALIZAR MANUTENÇÃO

    private Manutencao localizarManutencao(UUID familiaId, UUID manutencaoId) {

        return manutencaoRepository.findByIdAndFamiliaId(manutencaoId, familiaId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Manutenção não encontrada."));
    }

    // VALIDAR MANUTENÇÃO PARA ALTERAÇÃO

    private Manutencao validarManutencaoParaAlteracao(UUID familiaId, UUID manutencaoId) {

        var manutencao = manutencaoRepository.buscarParaAtualizacao(manutencaoId, familiaId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Manutenção não encontrada."));

        if (manutencao.getStatus() == StatusManutencao.CONCLUIDA || manutencao.getStatus() == StatusManutencao.CANCELADA) {

            throw new ResponseStatusException(HttpStatus.CONFLICT, "Não é permitido alterar cotações de uma manutenção finalizada.");
        }

        return manutencao;
    }

    // LOCALIZAR FORNECEDOR

    private Fornecedor localizarFornecedor(UUID familiaId, UUID fornecedorId) {

        return fornecedorRepository.findByIdAndFamiliaId(fornecedorId, familiaId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Fornecedor não encontrado."));
    }

    // LOCALIZAR COTAÇÃO

    private Cotacao localizarCotacao(UUID familiaId, UUID manutencaoId, UUID cotacaoId) {

        return repository.findByIdAndFamiliaId(cotacaoId, familiaId).filter(cotacao -> cotacao.getManutencaoId().equals(manutencaoId)).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cotação não encontrada."));
    }

    // LOCALIZAR COTAÇÃO COM BLOQUEIO

    private Cotacao localizarCotacaoParaAtualizacao(UUID familiaId, UUID manutencaoId, UUID cotacaoId) {

        return repository.buscarParaAtualizacao(cotacaoId, familiaId).filter(cotacao -> cotacao.getManutencaoId().equals(manutencaoId)).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cotação não encontrada."));
    }

    // LOCALIZAR ITEM

    private CotacaoItem localizarItem(UUID familiaId, UUID cotacaoId, UUID itemId) {

        return itemRepository.findByIdAndFamiliaIdAndCotacaoId(itemId, familiaId, cotacaoId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Item da cotação não encontrado."));
    }

    // VALIDAR LIMITE DO SUBTOTAL

    private void validarSubtotal(BigDecimal quantidade, BigDecimal valorUnitario) {

        BigDecimal subtotal = quantidade.multiply(valorUnitario).setScale(2, RoundingMode.HALF_UP);

        if (subtotal.compareTo(LIMITE_MONETARIO) > 0) {

            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O subtotal do item excede o limite permitido.");
        }
    }

    // RECALCULAR VALOR TOTAL DA COTAÇÃO

    private void recalcularValorTotal(Cotacao cotacao) {

        BigDecimal valorTotal = itemRepository.calcularValorTotal(cotacao.getFamiliaId(), cotacao.getId());

        if (valorTotal.compareTo(LIMITE_MONETARIO) > 0) {

            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O valor total da cotação excede o limite permitido.");
        }

        cotacao.atualizarValorTotal(valorTotal.setScale(2, RoundingMode.UNNECESSARY));

        repository.flush();
    }

    // DETALHAR COTAÇÃO

    private DadosDetalhamentoCotacao detalhar(Cotacao cotacao) {

        var fornecedor = localizarFornecedor(cotacao.getFamiliaId(), cotacao.getFornecedorId());

        var itens = itemRepository.findAllByFamiliaIdAndCotacaoId(cotacao.getFamiliaId(), cotacao.getId());

        return new DadosDetalhamentoCotacao(cotacao, fornecedor.getNome(), itens);
    }
}
