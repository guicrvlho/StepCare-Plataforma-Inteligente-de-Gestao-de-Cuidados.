CREATE TABLE medicamento (
    id              UUID PRIMARY KEY,
    paciente_id     UUID NOT NULL REFERENCES paciente(id),
    nome            VARCHAR(150) NOT NULL,
    dosagem         VARCHAR(50) NOT NULL,
    via             VARCHAR(50),
    exige_foto      BOOLEAN NOT NULL DEFAULT FALSE,
    ativo           BOOLEAN NOT NULL DEFAULT TRUE,
    criado_em       TIMESTAMPTZ NOT NULL,
    atualizado_em   TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_medicamento_paciente_id ON medicamento(paciente_id);

CREATE TABLE medicamento_horario (
    medicamento_id  UUID NOT NULL REFERENCES medicamento(id) ON DELETE CASCADE,
    horario         TIME NOT NULL
);

CREATE INDEX idx_medicamento_horario_medicamento_id ON medicamento_horario(medicamento_id);

CREATE TABLE estoque_medicamento (
    id                          UUID PRIMARY KEY,
    medicamento_id              UUID NOT NULL UNIQUE REFERENCES medicamento(id),
    quantidade_atual            INTEGER NOT NULL,
    quantidade_minima_alerta    INTEGER NOT NULL,
    unidade                     VARCHAR(20) NOT NULL,
    criado_em                   TIMESTAMPTZ NOT NULL,
    atualizado_em               TIMESTAMPTZ NOT NULL
);

CREATE TABLE dose_registro (
    id                  UUID PRIMARY KEY,
    medicamento_id      UUID NOT NULL REFERENCES medicamento(id),
    turno_id            UUID NOT NULL REFERENCES turno(id),
    horario_previsto    TIMESTAMPTZ NOT NULL,
    horario_aplicado    TIMESTAMPTZ,
    foto_url            VARCHAR(255),
    confirmado_por      UUID NOT NULL REFERENCES usuario(id),
    status              VARCHAR(10) NOT NULL
        CHECK (status IN ('OK', 'ATRASADO', 'PULADO')),
    criado_em           TIMESTAMPTZ NOT NULL,
    atualizado_em       TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_dose_registro_medicamento_id ON dose_registro(medicamento_id);
CREATE INDEX idx_dose_registro_turno_id ON dose_registro(turno_id);

-- Trava de dose dupla: só pode existir um registro OK por medicamento + horário previsto
CREATE UNIQUE INDEX ux_dose_registro_ok
    ON dose_registro(medicamento_id, horario_previsto)
    WHERE status = 'OK';
