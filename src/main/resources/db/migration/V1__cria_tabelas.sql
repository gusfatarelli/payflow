CREATE TABLE conta (
    id         BIGSERIAL PRIMARY KEY,
    titular    VARCHAR(120)   NOT NULL,
    cpf        VARCHAR(11)    NOT NULL UNIQUE,
    saldo      NUMERIC(15, 2) NOT NULL DEFAULT 0,
    versao     BIGINT         NOT NULL DEFAULT 0,
    criada_em  TIMESTAMP      NOT NULL,
    -- segunda linha de defesa: mesmo com bug no código o banco não aceita saldo negativo
    CONSTRAINT ck_conta_saldo_positivo CHECK (saldo >= 0)
);

CREATE TABLE transferencia (
    id                  BIGSERIAL PRIMARY KEY,
    conta_origem_id     BIGINT         NOT NULL REFERENCES conta (id),
    conta_destino_id    BIGINT         NOT NULL REFERENCES conta (id),
    valor               NUMERIC(15, 2) NOT NULL CHECK (valor > 0),
    chave_idempotencia  VARCHAR(64)    NOT NULL UNIQUE,
    criada_em           TIMESTAMP      NOT NULL
);

CREATE INDEX idx_transferencia_origem ON transferencia (conta_origem_id);
CREATE INDEX idx_transferencia_destino ON transferencia (conta_destino_id);

CREATE TABLE notificacao (
    id                BIGSERIAL PRIMARY KEY,
    conta_id          BIGINT       NOT NULL REFERENCES conta (id),
    transferencia_id  BIGINT       NOT NULL REFERENCES transferencia (id),
    mensagem          VARCHAR(255) NOT NULL,
    criada_em         TIMESTAMP    NOT NULL,
    CONSTRAINT uk_notificacao_conta_transferencia UNIQUE (conta_id, transferencia_id)
);

CREATE INDEX idx_notificacao_conta ON notificacao (conta_id);
