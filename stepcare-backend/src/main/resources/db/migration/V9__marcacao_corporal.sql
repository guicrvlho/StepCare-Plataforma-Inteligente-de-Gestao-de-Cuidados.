CREATE TABLE marcacao_corporal (
    id              UUID PRIMARY KEY,
    paciente_id     UUID NOT NULL REFERENCES paciente(id),
    descricao       TEXT NOT NULL,
    posicao_x       DOUBLE PRECISION NOT NULL,
    posicao_y       DOUBLE PRECISION NOT NULL,
    criado_por      UUID NOT NULL REFERENCES usuario(id),
    criado_em       TIMESTAMPTZ NOT NULL,
    atualizado_em   TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_marcacao_corporal_paciente_id ON marcacao_corporal(paciente_id);
