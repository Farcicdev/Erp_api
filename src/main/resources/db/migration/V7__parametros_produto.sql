CREATE TABLE produto_parametro (
    produto_id BIGINT PRIMARY KEY REFERENCES produtos(id),
    preco_venda NUMERIC(15,2) CHECK (preco_venda >= 0),
    estoque_minimo NUMERIC(15,3) NOT NULL DEFAULT 0 CHECK (estoque_minimo >= 0),
    versao BIGINT NOT NULL DEFAULT 0,
    atualizado_em TIMESTAMP WITH TIME ZONE NOT NULL,
    atualizado_por VARCHAR(255) NOT NULL
);
CREATE INDEX idx_venda_estoque_loja_recebimento ON venda_estoque(loja_id, recebido_em DESC, id DESC);
