CREATE SEQUENCE estoque_seq START WITH 1 INCREMENT BY 1;
CREATE TABLE estoque (
    id BIGINT PRIMARY KEY DEFAULT nextval('estoque_seq'),
    produto_id BIGINT NOT NULL CONSTRAINT fk_estoque_produto REFERENCES produtos(id),
    estoque_atual NUMERIC(15,3) NOT NULL DEFAULT 0,
    versao BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_estoque_produto UNIQUE (produto_id)
);
CREATE SEQUENCE movimentacao_estoque_seq START WITH 1 INCREMENT BY 1;
CREATE TABLE movimentacao_estoque (
    id BIGINT PRIMARY KEY DEFAULT nextval('movimentacao_estoque_seq'),
    estoque_id BIGINT NOT NULL CONSTRAINT fk_movimentacao_estoque_estoque REFERENCES estoque(id),
    usuario_id BIGINT NOT NULL CONSTRAINT fk_movimentacao_estoque_usuario REFERENCES usuarios(id),
    operacao_id UUID NOT NULL,
    tipo VARCHAR(20) NOT NULL CHECK (tipo IN ('ENTRADA', 'SAIDA')),
    origem VARCHAR(20) NOT NULL CHECK (origem IN ('MANUAL', 'VENDA', 'CANCELAMENTO')),
    venda_id UUID,
    quantidade NUMERIC(15,3) NOT NULL CHECK (quantidade > 0),
    saldo_anterior NUMERIC(15,3) NOT NULL,
    saldo_posterior NUMERIC(15,3) NOT NULL,
    motivo VARCHAR(500),
    ocorrido_em TIMESTAMP WITH TIME ZONE NOT NULL,
    criado_em TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_movimentacao_operacao UNIQUE (estoque_id, operacao_id),
    CONSTRAINT ck_movimentacao_origem CHECK ((origem = 'MANUAL' AND venda_id IS NULL) OR (origem <> 'MANUAL' AND venda_id IS NOT NULL)),
    CONSTRAINT ck_movimentacao_saldo CHECK (saldo_posterior = saldo_anterior + CASE WHEN tipo = 'ENTRADA' THEN quantidade ELSE -quantidade END)
);
CREATE INDEX idx_movimentacao_estoque_data ON movimentacao_estoque(estoque_id, criado_em);
CREATE INDEX idx_movimentacao_estoque_historico ON movimentacao_estoque(estoque_id, id);
CREATE SEQUENCE venda_estoque_seq START WITH 1 INCREMENT BY 1;
CREATE TABLE venda_estoque (
    id BIGINT PRIMARY KEY DEFAULT nextval('venda_estoque_seq'),
    loja_id BIGINT NOT NULL REFERENCES loja(id),
    venda_id UUID NOT NULL,
    ocorrido_em TIMESTAMP WITH TIME ZONE NOT NULL,
    recebido_em TIMESTAMP WITH TIME ZONE NOT NULL,
    cancelado_em TIMESTAMP WITH TIME ZONE,
    motivo_cancelamento VARCHAR(500),
    CONSTRAINT uk_venda_estoque UNIQUE(loja_id, venda_id)
);
CREATE TABLE venda_estoque_item (
    venda_estoque_id BIGINT NOT NULL REFERENCES venda_estoque(id),
    produto_id BIGINT NOT NULL REFERENCES produtos(id),
    quantidade NUMERIC(15,3) NOT NULL CHECK (quantidade > 0),
    PRIMARY KEY (venda_estoque_id, produto_id)
);
