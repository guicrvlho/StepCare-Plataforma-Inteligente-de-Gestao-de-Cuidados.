-- Check-in diário para quem mora sozinho: o paciente confirma "estou bem" a partir de um horário;
-- sem resposta até o fim da tolerância, a família é avisada.
ALTER TABLE paciente ADD COLUMN checkin_ativo BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE paciente ADD COLUMN checkin_horario TIME;
ALTER TABLE paciente ADD COLUMN checkin_tolerancia_min INTEGER NOT NULL DEFAULT 120;

CREATE TABLE checkin_diario (
    id                  UUID PRIMARY KEY,
    paciente_id         UUID NOT NULL REFERENCES paciente(id),
    data                DATE NOT NULL,
    respondido_em       TIMESTAMPTZ,
    respondido_por      UUID REFERENCES usuario(id),
    alerta_enviado_em   TIMESTAMPTZ,
    criado_em           TIMESTAMPTZ NOT NULL,
    atualizado_em       TIMESTAMPTZ NOT NULL,
    CONSTRAINT ux_checkin_paciente_data UNIQUE (paciente_id, data)
);
