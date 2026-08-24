CREATE TABLE convite_cuidador (
    id              UUID PRIMARY KEY,
    familia_id      UUID NOT NULL REFERENCES familia(id),
    email           VARCHAR(180) NOT NULL,
    token           VARCHAR(100) NOT NULL UNIQUE,
    status          VARCHAR(15) NOT NULL DEFAULT 'PENDENTE'
        CHECK (status IN ('PENDENTE', 'ACEITO', 'EXPIRADO', 'CANCELADO')),
    convidado_por   UUID NOT NULL REFERENCES usuario(id),
    expira_em       TIMESTAMPTZ NOT NULL,
    criado_em       TIMESTAMPTZ NOT NULL,
    atualizado_em   TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_convite_cuidador_familia_id ON convite_cuidador(familia_id);
CREATE INDEX idx_convite_cuidador_email ON convite_cuidador(email);
