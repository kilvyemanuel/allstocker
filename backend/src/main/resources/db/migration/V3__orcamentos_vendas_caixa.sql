CREATE TABLE orcamento(
    id UUID PRIMARY KEY,
    cliente_id UUID REFERENCES cliente(id),
    validade DATE NOT NULL,
    status VARCHAR(10) NOT NULL
        CHECK(status IN ('ABERTO', 'CONVERTIDO', 'CANCELADO')),
    desconto NUMERIC(12, 2) NOT NULL
        CHECK (desconto >= 0),
    total NUMERIC(12, 2) NOT NULL
        CHECK (total >= 0),
    usuario_id UUID REFERENCES usuario(id) NOT NULL,
    criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE item_orcamento(
    id UUID PRIMARY KEY,
    orcamento_id UUID REFERENCES orcamento(id) NOT NULL,
    produto_id UUID REFERENCES produto(id) NOT NULL,
    quantidade NUMERIC(12, 3) NOT NULL
        CHECK(quantidade > 0),
    preco_unitario NUMERIC(12, 2) NOT NULL
        CHECK (preco_unitario >= 0)
);

CREATE TABLE caixa(
    id UUID PRIMARY KEY,
    operador_id UUID REFERENCES usuario(id) NOT NULL,
    aberto_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    fechado_em TIMESTAMPTZ,
    saldo_inicial NUMERIC(12, 2) NOT NULL
        CHECK (saldo_inicial >= 0),
    esperado NUMERIC(12, 2),
    contado NUMERIC(12, 2),
    diferenca NUMERIC(12, 2),
    justificativa TEXT,
    status VARCHAR(7) NOT NULL
        CHECK(status IN ('ABERTO', 'FECHADO'))
);

CREATE TABLE venda(
    id UUID PRIMARY KEY,
    cliente_id UUID REFERENCES cliente(id),
    orcamento_id UUID REFERENCES orcamento(id) UNIQUE,
    caixa_id UUID REFERENCES caixa(id),
    usuario_id UUID REFERENCES usuario(id) NOT NULL,
    status VARCHAR(10) NOT NULL
        CHECK(status in ('CONFIRMADA', 'CANCELADA')),
    desconto NUMERIC(12, 2) NOT NULL
        CHECK (desconto >= 0),
    total NUMERIC(12, 2) NOT NULL
        CHECK (total >= 0),
    criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE item_venda(
    id UUID PRIMARY KEY,
    venda_id UUID REFERENCES venda(id) NOT NULL,
    produto_id UUID REFERENCES produto(id) NOT NULL,
    quantidade NUMERIC(12, 3) NOT NULL
        CHECK(quantidade > 0),
    preco_unitario NUMERIC(12, 2) NOT NULL
        CHECK (preco_unitario >= 0),
    custo_unitario NUMERIC(12, 4) NOT NULL
        CHECK (custo_unitario >= 0)
);

CREATE TABLE pagamento(
    id UUID PRIMARY KEY,
    venda_id UUID REFERENCES venda(id) NOT NULL,
    forma VARCHAR(8) NOT NULL
        CHECK(forma in ('DINHEIRO', 'PIX', 'DEBITO', 'CREDITO')),
    valor NUMERIC(12, 2) NOT NULL
        CHECK(valor > 0)
);

CREATE TABLE movimento_caixa(
    id UUID PRIMARY KEY,
    caixa_id UUID REFERENCES caixa(id) NOT NULL,
    tipo VARCHAR(11) NOT NULL
        CHECK(tipo IN ('VENDA', 'RECEBIMENTO', 'PAGAMENTO', 'SUPRIMENTO', 'SANGRIA', 'DEVOLUCAO')),
    forma VARCHAR(8) NOT NULL
            CHECK(forma in ('DINHEIRO', 'PIX', 'DEBITO', 'CREDITO')),
    valor NUMERIC(12, 2) NOT NULL
        CHECK (
                (tipo IN ('VENDA', 'RECEBIMENTO', 'SUPRIMENTO') AND valor > 0)
                OR (tipo IN ('SANGRIA', 'PAGAMENTO', 'DEVOLUCAO') AND valor < 0)
            ),
    origem_tipo TEXT,
    origem_id UUID,
    criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX idx_caixa_operador_aberto ON caixa(operador_id) WHERE status = 'ABERTO';

CREATE INDEX idx_venda_criado_em ON venda(criado_em);

CREATE INDEX idx_movimento_caixa_caixa_id ON movimento_caixa(caixa_id);

CREATE INDEX idx_item_orcamento_orcamento_id ON item_orcamento(orcamento_id);

CREATE INDEX idx_item_venda_venda_id ON item_venda(venda_id);