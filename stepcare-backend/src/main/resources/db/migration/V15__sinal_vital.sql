-- Sinais vitais registrados por cuidador, Responsável ou pelo próprio paciente.
-- valor2 só é usado na pressão arterial (diastólica).
CREATE TABLE sinal_vital (
    id              UUID PRIMARY KEY,
    paciente_id     UUID NOT NULL REFERENCES paciente(id),
    tipo            VARCHAR(25) NOT NULL CHECK (tipo IN (
        'PRESSAO_ARTERIAL', 'GLICEMIA', 'TEMPERATURA', 'SATURACAO', 'FREQUENCIA_CARDIACA', 'PESO')),
    valor           DOUBLE PRECISION NOT NULL,
    valor2          DOUBLE PRECISION,
    medido_em       TIMESTAMPTZ NOT NULL,
    fora_da_faixa   BOOLEAN NOT NULL DEFAULT FALSE,
    observacao      TEXT,
    registrado_por  UUID NOT NULL REFERENCES usuario(id),
    criado_em       TIMESTAMPTZ NOT NULL,
    atualizado_em   TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_sinal_vital_paciente_tipo ON sinal_vital(paciente_id, tipo, medido_em);
