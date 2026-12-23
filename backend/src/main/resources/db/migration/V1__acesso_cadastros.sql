CREATE TABLE usuario(
    id UUID PRIMARY KEY,
    nome VARCHAR(120) NOT NULL,
    email VARCHAR(160) NOT NULL UNIQUE,
    senha_hash VARCHAR(255) NOT NULL,
    perfil VARCHAR(20) NOT NULL
        CHECK(perfil IN ('ADMIN', 'VENDEDOR', 'CAIXA', 'ESTOQUISTA', 'FINANCEIRO')),
    ativo BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE refresh_token(
    id UUID PRIMARY KEY,
    usuario_id UUID REFERENCES usuario(id) NOT NULL,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    expira_em TIMESTAMPTZ NOT NULL,
    revogado BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE TABLE categoria(
    id UUID PRIMARY KEY,
    nome VARCHAR(80) UNIQUE NOT NULL
);

CREATE TABLE produto(
    id UUID PRIMARY KEY,
    sku VARCHAR(40) NOT NULL UNIQUE,
    codigo_barras VARCHAR(20) UNIQUE,
    nome VARCHAR(160) NOT NULL,
    unidade VARCHAR(6) NOT NULL,
    categoria_id UUID REFERENCES categoria(id),
    preco_venda NUMERIC(12, 2) NOT NULL
        CHECK(preco_venda >= 0),
    custo_medio NUMERIC(12, 4) NOT NULL
        CHECK(custo_medio >= 0)
        DEFAULT 0,
    saldo NUMERIC(12, 3) NOT NULL
        CHECK(saldo >= 0)
        DEFAULT 0,
    estoque_minimo NUMERIC(12, 3) NOT NULL
        CHECK(estoque_minimo >= 0)
        DEFAULT 0,
    criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    atualizado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    versao BIGINT NOT NULL DEFAULT 0
);

CREATE TABLE cliente(
    id UUID PRIMARY KEY,
    nome VARCHAR(150) NOT NULL,
    documento VARCHAR(14) NOT NULL UNIQUE,
    telefone VARCHAR(20) NOT NULL,
    email VARCHAR(150) NOT NULL,
    ativo BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE fornecedor(
    id UUID PRIMARY KEY,
    nome VARCHAR(150) NOT NULL,
    documento VARCHAR(14) NOT NULL UNIQUE,
    telefone VARCHAR(20) NOT NULL,
    email VARCHAR(150) NOT NULL,
    ativo BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE UNIQUE INDEX idx_cliente_email_normalizado
ON cliente (LOWER(TRIM(email)));

CREATE INDEX idx_produto_categoria ON produto (categoria_id);

CREATE INDEX idx_produto_nome ON produto (lower(nome));

CREATE UNIQUE INDEX idx_fornecedor_email_normalizado
ON fornecedor (LOWER(TRIM(email)));

CREATE UNIQUE INDEX idx_usuario_email_normalizado
ON usuario (LOWER(TRIM(email)));

