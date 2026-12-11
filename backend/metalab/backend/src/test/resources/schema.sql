CREATE TABLE IF NOT EXISTS rate_limit_tentativas (
    chave_hash CHAR(64) PRIMARY KEY,
    falhas INT NOT NULL,
    inicio_em TIMESTAMP WITH TIME ZONE NOT NULL
);
