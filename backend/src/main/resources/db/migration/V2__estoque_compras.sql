CREATE TABLE movimentacao_estoque(
    id UUID PRIMARY KEY,
    produto_id UUID REFERENCES produto(id) NOT NULL,
    tipo VARCHAR(10) NOT NULL
        CHECK(tipo IN ('ENTRADA', 'SAIDA', 'AJUSTE', 'ESTORNO')),
    quantidade NUMERIC(12, 3) NOT NULL,
    saldo_resultante NUMERIC(12, 3) NOT NULL
        CHECK (saldo_resultante >= 0),
    origem_tipo VARCHAR(30) NOT NULL,
    origem_id UUID,
    motivo VARCHAR(255),
    usuario_id UUID REFERENCES usuario(id) NOT NULL,
    criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE compra(
    id UUID PRIMARY KEY,
    fornecedor_id UUID REFERENCES fornecedor(id) NOT NULL,
    data DATE NOT NULL DEFAULT CURRENT_DATE,
    total NUMERIC(12, 2) NOT NULL
        CHECK (total >= 0),
    status VARCHAR(20) NOT NULL
        CHECK(status IN ('CONFIRMADA', 'CANCELADA')),
    usuario_id UUID REFERENCES usuario(id) NOT NULL,
    criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE item_compra(
    id UUID PRIMARY KEY,
    compra_id UUID REFERENCES compra(id) NOT NULL,
    produto_id UUID REFERENCES produto(id) NOT NULL,
    quantidade NUMERIC(12, 3) NOT NULL
        CHECK(quantidade > 0),
    custo_unitario NUMERIC(12, 4) NOT NULL
        CHECK (custo_unitario >= 0)
);

CREATE INDEX idx_movimentacao_estoque_produto_criado
    ON movimentacao_estoque (produto_id, criado_em);

CREATE INDEX idx_compra_fornecedor ON compra (fornecedor_id);
CREATE INDEX idx_item_compra_compra ON item_compra (compra_id);
CREATE INDEX idx_item_compra_produto ON item_compra (produto_id);

DROP INDEX idx_cliente_email_normalizado;
DROP INDEX  idx_fornecedor_email_normalizado;