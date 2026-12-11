--liquibase formatted sql

--changeset metalab:006-rate-limit-e-indices
-- Buckets de tentativas são compartilhados entre instâncias e sobrevivem a reinícios.
-- A chave é SHA-256 de e-mail + IP; nenhum dado pessoal fica gravado nesta tabela.
CREATE TABLE rate_limit_tentativas (
    chave_hash CHAR(64) PRIMARY KEY,
    falhas     INT NOT NULL,
    inicio_em  TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_rate_limit_falhas CHECK (falhas >= 0)
);

ALTER TABLE rate_limit_tentativas ENABLE ROW LEVEL SECURITY;

CREATE INDEX ix_webhook_logs_pendentes
    ON webhook_logs (status, proxima_tentativa, criado_em);
