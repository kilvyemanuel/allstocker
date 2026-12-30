CREATE TABLE titulo(
    id UUID PRIMARY KEY,
    tipo VARCHAR(7) NOT NULL
        CHECK(tipo IN ('PAGAR', 'RECEBER')),
    cliente_id UUID REFERENCES cliente(id),
    fornecedor_id UUID REFERENCES fornecedor(id),
    venda_id UUID REFERENCES venda(id),
    compra_id UUID REFERENCES compra(id),
    parcela INTEGER NOT NULL,
    valor NUMERIC(12, 2) NOT NULL
        CHECK(valor > 0),
    saldo_aberto NUMERIC(12, 2) NOT NULL
        CHECK(saldo_aberto >= 0 AND saldo_aberto <= valor),
    vencimento DATE NOT NULL,
    status VARCHAR(9) NOT NULL
        CHECK(status IN ('ABERTO', 'PARCIAL', 'PAGO', 'CANCELADO'))
);

CREATE TABLE baixa_titulo(
    id UUID PRIMARY KEY,
    titulo_id UUID REFERENCES titulo(id) NOT NULL,
    caixa_id UUID REFERENCES caixa(id),
    valor NUMERIC(12, 2) NOT NULL
        CHECK(valor > 0),
    juros NUMERIC(12, 2) NOT NULL DEFAULT 0
        CHECK (juros >= 0),
    desconto NUMERIC(12, 2) NOT NULL DEFAULT 0
        CHECK (desconto >= 0),
    forma VARCHAR(8) NOT NULL
                CHECK(forma in ('DINHEIRO', 'PIX', 'DEBITO', 'CREDITO')),
    criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_titulo_status_vencimento
    ON titulo(status, vencimento);

CREATE INDEX idx_titulo_cliente
    ON titulo(cliente_id);

CREATE INDEX idx_titulo_fornecedor
    ON titulo(fornecedor_id);

CREATE INDEX idx_titulo_venda
    ON titulo(venda_id);

CREATE INDEX idx_titulo_compra
    ON titulo(compra_id);

CREATE INDEX idx_baixa_titulo
    ON baixa_titulo(titulo_id);

CREATE INDEX idx_baixa_caixa
    ON baixa_titulo(caixa_id);