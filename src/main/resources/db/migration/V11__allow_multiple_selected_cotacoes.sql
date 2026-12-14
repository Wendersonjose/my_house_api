-- V11 - Permitir multiplas cotacoes selecionadas
-- para uma mesma manutencao.

DROP INDEX financas.uk_cotacao_selecionada_manutencao;

CREATE INDEX idx_cotacao_selecionada_manutencao
    ON financas.fin_cotacao (familia_id, manutencao_id)
    WHERE selecionada = TRUE;