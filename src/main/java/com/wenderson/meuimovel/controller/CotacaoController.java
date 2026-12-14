
package com.wenderson.meuimovel.controller;

import com.wenderson.meuimovel.domain.cotacao.*;
import com.wenderson.meuimovel.infra.security.UsuarioAutenticado;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(
        "/familias/{familiaId}/manutencoes/{manutencaoId}/cotacoes"
)
public class CotacaoController {

    private final CotacaoService service;
    private final UsuarioAutenticado usuario;

    // CONSTRUTOR

    public CotacaoController(
            CotacaoService service,
            UsuarioAutenticado usuario
    ) {
        this.service = service;
        this.usuario = usuario;
    }

    // CADASTRAR COTAÇÃO

    @PostMapping
    public ResponseEntity<DadosDetalhamentoCotacao> cadastrar(
            @PathVariable UUID familiaId,
            @PathVariable UUID manutencaoId,
            @RequestBody @Valid DadosCadastroCotacao dados
    ) {

        var cotacao = service.cadastrar(
                familiaId,
                usuario.obterUsuarioId(),
                manutencaoId,
                dados
        );

        URI uri = URI.create(
                "/familias/" + familiaId
                        + "/manutencoes/" + manutencaoId
                        + "/cotacoes/" + cotacao.id()
        );

        return ResponseEntity
                .created(uri)
                .body(cotacao);
    }

    // LISTAR COTAÇÕES

    @GetMapping
    public ResponseEntity<List<DadosListagemCotacao>> listar(
            @PathVariable UUID familiaId,
            @PathVariable UUID manutencaoId
    ) {

        var cotacoes = service.listar(
                familiaId,
                usuario.obterUsuarioId(),
                manutencaoId
        );

        return ResponseEntity.ok(cotacoes);
    }

    // BUSCAR COTAÇÃO

    @GetMapping("/{cotacaoId}")
    public ResponseEntity<DadosDetalhamentoCotacao> buscar(
            @PathVariable UUID familiaId,
            @PathVariable UUID manutencaoId,
            @PathVariable UUID cotacaoId
    ) {

        var cotacao = service.buscar(
                familiaId,
                usuario.obterUsuarioId(),
                manutencaoId,
                cotacaoId
        );

        return ResponseEntity.ok(cotacao);
    }

    // ATUALIZAR COTAÇÃO

    @PutMapping("/{cotacaoId}")
    public ResponseEntity<DadosDetalhamentoCotacao> atualizar(
            @PathVariable UUID familiaId,
            @PathVariable UUID manutencaoId,
            @PathVariable UUID cotacaoId,
            @RequestBody @Valid DadosAtualizacaoCotacao dados
    ) {

        var cotacao = service.atualizar(
                familiaId,
                usuario.obterUsuarioId(),
                manutencaoId,
                cotacaoId,
                dados
        );

        return ResponseEntity.ok(cotacao);
    }

    // ADICIONAR ITEM À COTAÇÃO

    @PostMapping("/{cotacaoId}/itens")
    public ResponseEntity<DadosDetalhamentoCotacao> adicionarItem(
            @PathVariable UUID familiaId,
            @PathVariable UUID manutencaoId,
            @PathVariable UUID cotacaoId,
            @RequestBody @Valid DadosCadastroCotacaoItem dados
    ) {

        var cotacao = service.adicionarItem(
                familiaId,
                usuario.obterUsuarioId(),
                manutencaoId,
                cotacaoId,
                dados
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(cotacao);
    }

    // ATUALIZAR ITEM DA COTAÇÃO

    @PutMapping("/{cotacaoId}/itens/{itemId}")
    public ResponseEntity<DadosDetalhamentoCotacao> atualizarItem(
            @PathVariable UUID familiaId,
            @PathVariable UUID manutencaoId,
            @PathVariable UUID cotacaoId,
            @PathVariable UUID itemId,
            @RequestBody @Valid DadosAtualizacaoCotacaoItem dados
    ) {

        var cotacao = service.atualizarItem(
                familiaId,
                usuario.obterUsuarioId(),
                manutencaoId,
                cotacaoId,
                itemId,
                dados
        );

        return ResponseEntity.ok(cotacao);
    }

    // EXCLUIR ITEM DA COTAÇÃO

    @DeleteMapping("/{cotacaoId}/itens/{itemId}")
    public ResponseEntity<DadosDetalhamentoCotacao> excluirItem(
            @PathVariable UUID familiaId,
            @PathVariable UUID manutencaoId,
            @PathVariable UUID cotacaoId,
            @PathVariable UUID itemId
    ) {

        var cotacao = service.excluirItem(
                familiaId,
                usuario.obterUsuarioId(),
                manutencaoId,
                cotacaoId,
                itemId
        );

        return ResponseEntity.ok(cotacao);
    }

    // SELECIONAR COTAÇÃO

    @PutMapping("/{cotacaoId}/selecionar")
    public ResponseEntity<DadosDetalhamentoCotacao> selecionar(
            @PathVariable UUID familiaId,
            @PathVariable UUID manutencaoId,
            @PathVariable UUID cotacaoId
    ) {

        var cotacao = service.selecionar(
                familiaId,
                usuario.obterUsuarioId(),
                manutencaoId,
                cotacaoId
        );

        return ResponseEntity.ok(cotacao);
    }

    // DESMARCAR SELEÇÃO

    @PutMapping("/{cotacaoId}/desmarcar")
    public ResponseEntity<DadosDetalhamentoCotacao> desmarcarSelecao(
            @PathVariable UUID familiaId,
            @PathVariable UUID manutencaoId,
            @PathVariable UUID cotacaoId
    ) {

        var cotacao = service.desmarcarSelecao(
                familiaId,
                usuario.obterUsuarioId(),
                manutencaoId,
                cotacaoId
        );

        return ResponseEntity.ok(cotacao);
    }
}
